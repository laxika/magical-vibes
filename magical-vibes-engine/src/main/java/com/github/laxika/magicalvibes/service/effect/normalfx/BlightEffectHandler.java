package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.service.effect.ReflexiveAbilitySupport;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AfterCountersPutEffect;
import com.github.laxika.magicalvibes.model.effect.BlightEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves the blight action after its optional may choice has been accepted. */
@Component
@RequiredArgsConstructor
public class BlightEffectHandler implements NormalEffectHandlerBean, GoesOnAfterCounters {

    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    @Autowired
    @Lazy
    private EffectResolutionService effectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BlightEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        BlightEffect blight = (BlightEffect) effect;
        UUID playerId = subjectResolutionService.player(gameData, entry, effect, blight.player());
        if (playerId != null) {
            resolveForPlayer(gameData, entry, blight, playerId);
        }
    }

    public void resolveForPlayer(GameData gameData, StackEntry entry, BlightEffect blight,
                                 UUID controllerId) {
        List<UUID> creatureIds = controlledCreatureIds(gameData, controllerId);

        if (creatureIds.isEmpty()) {
            return;
        }

        if (creatureIds.size() == 1) {
            Permanent creature = gameQueryService.findPermanentById(gameData, creatureIds.getFirst());
            if (creature != null) {
                placeCountersAndQueueThen(gameData, entry, creature, blight, controllerId);
            }
            return;
        }

        playerInputService.beginPermanentChoice(gameData, controllerId, creatureIds,
                new PermanentChoiceContext.BlightCreatureChoice(controllerId, entry.getCard(),
                        entry.getSourcePermanentId(), blight),
                entry.getCard().getName() + " - Choose a creature to blight.");
    }

    /**
     * {@code playerId} blights {@code creature}: they put the counters on it (CR 701.68a), once its controller has
     * ordered their replacements (CR 616.1), and what blighting it does follows.
     */
    public void placeCountersAndQueueThen(GameData gameData, StackEntry entry, Permanent creature,
                                          BlightEffect blight, UUID playerId) {
        if (gameQueryService.counterReplacements().cantHaveCounters(gameData, creature)
                || gameQueryService.counterReplacements().cantHaveMinusOneMinusOneCounters(gameData, creature)) {
            return;
        }
        if (blight.thenEffect() == null) {
            simultaneousCounterSupport.putOn(gameData, entry, creature, CounterType.MINUS_ONE_MINUS_ONE,
                    blight.count(), playerId);
            return;
        }
        if (blight.thenEffectTargets()) {
            simultaneousCounterSupport.putThenGoOn(gameData, entry, List.of(new ChoiceContext.PlannedCounters(
                    creature.getId(), CounterType.MINUS_ONE_MINUS_ONE, blight.count(), playerId)), blight);
            return;
        }
        StackEntry followUp = StackEntry.carrier(entry.getCard(),
                entry.getControllerId(),
                entry.getDescription(),
                new ArrayList<>(List.of(new PutCountersEffect(Subjects.named(creature.getId()),
                        CounterType.MINUS_ONE_MINUS_ONE, blight.count()), blight.thenEffect())),
                creature.getId(),
                entry.getSourcePermanentId());
        followUp.setNonTargeting(true);
        followUp.setTriggeringPermanentId(creature.getId());
        followUp.setSourcePermanentSnapshot(entry.getSourcePermanentSnapshot());
        // "If you do" is part of the resolving ability (CR 608.2c). A blight chosen after the resolution parked for the
        // pick resolves it nested in that parked resolution, which then finishes and leaves the stack (CR 608.2n).
        effectResolutionService.resolveNestedInCurrentResolution(gameData, followUp);
    }

    @Override
    public void goOnAfterCounters(GameData gameData, StackEntry entry, AfterCountersPutEffect step) {
        // "When you do" is an ability of its own (CR 603.12): the stack door chooses its target as it goes on the stack,
        // after the resolution and the state-based actions (CR 704.3), so a creature the blight put to zero toughness
        // can't be chosen.
        triggeredAbilityStackService.putMade(gameData, ReflexiveAbilitySupport.record(gameData, entry, List.of(((BlightEffect) step.effect()).thenEffect())));
    }

    private List<UUID> controlledCreatureIds(GameData gameData, UUID controllerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) {
            return List.of();
        }
        return battlefield.stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .filter(permanent -> !gameQueryService.counterReplacements().cantHaveCounters(gameData, permanent))
                .filter(permanent -> !gameQueryService.counterReplacements()
                        .cantHaveMinusOneMinusOneCounters(gameData, permanent))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .map(Permanent::getId)
                .toList();
    }
}
