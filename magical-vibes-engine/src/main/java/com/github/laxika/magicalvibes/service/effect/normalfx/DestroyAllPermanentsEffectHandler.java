package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyAllPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.EffectHandler;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Destroys every matching permanent on every battlefield as one event and records the step on the entry's resolution
 * scratchpad: the departure of every permanent it was told to destroy, so {@code StepKind.DESTROY}'s outcome is those
 * actually destroyed (wherever a replacement put them; indestructible and regenerated ones were not) with their
 * controllers as they were destroyed (CR 608.2h). It records even when nothing was destroyed.
 *
 * <p>The per-destroyed-permanent rider ({@code thenEffect}) is resolved after the destruction with the count of
 * permanents destroyed and their controllers stamped onto the entry's event values. When this effect is a
 * step of the resolution, the rider becomes the next step of the same entry; dispatched by another handler, it
 * resolves at once on a derived stack entry carrying those values.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DestroyAllPermanentsEffectHandler implements NormalEffectHandlerBean, AsksDeathReplacementsFirst {

    private final DestructionSupport destructionSupport;
    private final PredicateEvaluationService predicateEvaluationService;
    private final EffectHandlerRegistry effectHandlerRegistry;
    private final GameOutcomeService gameOutcomeService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DestroyAllPermanentsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (DestroyAllPermanentsEffect) effect;
        entry.recordDestroyDepartures(List.of());
        // Whether this effect is the step the resolution loop is resolving on this entry (not one another
        // handler dispatches on an entry of its own), read before the destruction consumes the mark.
        boolean resolvesAsStep = gameData.stepDepartureEffect == effect;
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(entry.getCard().getId())
                .withSourceControllerId(entry.getControllerId())
                .withSourcePermanentId(entry.getSourcePermanentId())
                .withSourcePermanentSnapshot(entry.getSourcePermanentSnapshot())
                .withXValue(entry.getXValue());

        List<Permanent> toDestroy = new ArrayList<>();
        // Controllers are captured before destruction — afterwards the permanents are gone and their
        // controller can no longer be looked up (needed by per-permanent-controller riders).
        Map<UUID, UUID> controllerByPermanentId = new HashMap<>();
        gameData.forEachBattlefield((playerId, battlefield) -> {
            for (Permanent perm : battlefield) {
                if (predicateEvaluationService.matchesPermanentPredicate(perm, e.filter(), filterContext)) {
                    toDestroy.add(perm);
                    controllerByPermanentId.put(perm.getId(), playerId);
                }
            }
        });

        DestructionSupport.BatchOutcome outcome = destructionSupport.destroyBatchWithOutcome(
                gameData, toDestroy, entry.getCard().getName(), false);
        entry.recordDestroyDepartures(outcome.results());
        // A permanent a replacement exiled or moved elsewhere instead of its graveyard was still destroyed
        // this way (Fumigate and Death Begets Life rulings).
        List<Permanent> destroyed = outcome.destroyed();

        // One controller per destroyed permanent, so a per-permanent rider asks a player once for each of theirs.
        List<UUID> destroyedControllerIds = new ArrayList<>();
        for (Permanent perm : destroyed) {
            UUID controllerId = controllerByPermanentId.get(perm.getId());
            if (controllerId != null) {
                destroyedControllerIds.add(controllerId);
            }
        }

        int destroyedCount = destroyed.size();
        // CR 608.2c: the rider follows the destruction. As a step of its own on this entry it resolves in
        // its own window, so a question it asks before its first change (Lich's Duel Mastery's sacrifice for
        // Deadly Tempest's life loss) reruns only the rider, never the destruction.
        if (resolvesAsStep && entry.getResolvingEffectIndex() >= 0) {
            stampRiderValues(entry, destroyedCount, destroyedControllerIds);
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(e.thenEffect()));
            return;
        }

        StackEntry thenEntry = StackEntry.derivedFrom(entry, entry.getCard(), entry.getControllerId(),
                entry.getDescription(), List.of(e.thenEffect()), entry.getTargetId(), entry.getSourcePermanentId());
        stampRiderValues(thenEntry, destroyedCount, destroyedControllerIds);
        thenEntry.setSourcePermanentSnapshot(entry.getSourcePermanentSnapshot());

        EffectHandler handler = effectHandlerRegistry.getHandler(e.thenEffect());
        if (handler != null) {
            handler.resolve(gameData, thenEntry, e.thenEffect());
        } else {
            log.warn("Game {} - No handler for then-effect: {}", gameData.id, e.thenEffect().getClass().getSimpleName());
        }

        gameOutcomeService.checkWinCondition(gameData);
    }

    private static void stampRiderValues(StackEntry riderEntry, int destroyedCount, List<UUID> destroyedControllerIds) {
        riderEntry.setEventValue(destroyedCount);
        riderEntry.setEventPlayerIds(destroyedControllerIds);
    }
}
