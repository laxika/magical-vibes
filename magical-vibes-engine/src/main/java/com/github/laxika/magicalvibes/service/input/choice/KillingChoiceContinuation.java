package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureCause;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.LandEquilibriumSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A permanent chosen to be sacrificed or kept while the rest die:
 * <ul>
 *   <li>the legend kept by the legend rule, the others put into their owners' graveyards (CR 704.5j);</li>
 *   <li>the land sacrificed for a Land Equilibrium replacement, then the next one or the land play's entry.</li>
 * </ul>
 * Each changes nothing before it kills, so a creature's competing death replacements are asked about first (CR 616.1)
 * and the answer is applied again once they are chosen. Each ends with {@link Epilogue#FINISH}
 * ({@link Epilogue#NONE} when the next Land Equilibrium sacrifice or the land's entry asked
 * something). A chosen permanent that is gone is refused and the prompt stays.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KillingChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final DestructionSupport destructionSupport;
    private final DepartureService departureService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final ObjectProvider<LandEquilibriumSupport> landEquilibriumSupport;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.LegendRule.class,
                PermanentChoiceContext.LandEquilibriumSacrifice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        Permanent chosen = gameQueryService.findPermanentById(gameData, chosenId);
        switch (context) {
            case PermanentChoiceContext.LandEquilibriumSacrifice landEquilibrium -> {
                if (chosen == null
                        || !gameData.playerBattlefields.getOrDefault(landEquilibrium.sacrificingPlayerId(), List.of())
                        .contains(chosen)
                        || !gameQueryService.isLand(gameData, chosen)) {
                    throw new IllegalStateException("Chosen land no longer exists");
                }
            }
            default -> {
            }
        }
    }

    @Override
    public boolean killsBeforeChangingAnything(PermanentChoiceContext context, UUID chosenId) {
        return true;
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        return switch (context) {
            case PermanentChoiceContext.LegendRule ctx -> legendRule(gameData, player.getId(), chosenId, ctx);
            case PermanentChoiceContext.LandEquilibriumSacrifice ctx ->
                    landEquilibriumSacrifice(gameData, chosenId, ctx);
            default -> throw new IllegalStateException("Not a sacrifice or destroy choice: " + context);
        };
    }

    /**
     * Keeps {@code permanentId} and puts the other legends of the choice into their owners' graveyards, one event
     * (CR 704.5j). The removals can cascade (a lost anthem making marked damage lethal) and another legend violation
     * may still exist: the epilogue checks state-based actions again, which repeats until settled, and resumes any
     * resolution parked by a mid-effect legend check.
     */
    private Epilogue legendRule(GameData gameData, UUID playerId, UUID permanentId,
                                PermanentChoiceContext.LegendRule legendRule) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        List<Permanent> toRemove = new ArrayList<>();
        for (Permanent perm : battlefield) {
            // Legends exempt from the rule (e.g. Cadric's tokens) were never candidates and stay
            if (legendRule.candidateIds().contains(perm.getId()) && !perm.getId().equals(permanentId)) {
                toRemove.add(perm);
            }
        }
        departureService.departNow(gameData, DepartureBatch.of(toRemove.stream()
                        .map(perm -> new DepartureIntent(perm.getId(), DepartureCause.OTHER))
                        .toList()),
                DepartureService.Hooks.afterEach((intent, perm, snapshot, leftFor) -> {
                    if (leftFor == null) {
                        return;
                    }
                    gameLogService.append(gameData,
                            GameLog.cardThen(perm.getCard(), " is put into the graveyard (legend rule)."));
                    log.info("Game {} - {} sent to graveyard by legend rule", gameData.id, perm.getCard().getName());
                }));

        permanentRemovalService.removeOrphanedAuras(gameData);
        return Epilogue.FINISH;
    }

    /**
     * Sacrifices the chosen land for one Land Equilibrium replacement, then applies the next one; when none is left,
     * the land play's entry abilities follow.
     */
    private Epilogue landEquilibriumSacrifice(GameData gameData, UUID permanentId,
                                              PermanentChoiceContext.LandEquilibriumSacrifice context) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        destructionSupport.sacrificeAndLog(gameData, target, context.sacrificingPlayerId());
        if (landEquilibriumSupport.getObject().beginNext(gameData, context.sacrificingPlayerId(),
                context.enteringCard(), context.landPlay(), context.remainingReplacements() - 1)) {
            return Epilogue.NONE;
        }

        if (context.landPlay()) {
            battlefieldEntryService.processLandETBEffects(
                    gameData, context.sacrificingPlayerId(), context.enteringCard());
        }
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.FINISH;
    }
}
