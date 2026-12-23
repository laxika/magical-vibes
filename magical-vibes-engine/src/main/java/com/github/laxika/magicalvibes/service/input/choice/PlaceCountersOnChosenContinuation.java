package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.SimultaneousCounterSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Puts counters on the permanents chosen while an effect resolves, as the effect parked in
 * {@code pendingEffectResolutionEntry} puts them: on the one chosen permanent of the controller's (exactly one when the
 * record is mandatory), on each chosen matching permanent the answering player still controls, on one chosen
 * permanent on any battlefield, on one chosen permanent with the placement attributed to the choosing player, or on
 * one chosen permanent that the following effect then refers to. A permanent that has left the battlefield gets
 * nothing. A cumulative-upkeep payment of counters on an opponent's creatures picks one creature at a time; the
 * counters go on together after the last pick. Each ends keeping the priority passes, as an answer in the middle of a
 * resolution; a cumulative-upkeep pick that asks for the next creature ends with that prompt.
 */
@Component
@RequiredArgsConstructor
public class PlaceCountersOnChosenContinuation
        implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ResolutionCostPaymentService resolutionCostPaymentService;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.OwnPermanentCounterPlacement.class,
                MultiPermanentChoiceContext.OwnPermanentCounterPlacementOnChosenPermanents.class,
                MultiPermanentChoiceContext.AnyPermanentCounterPlacement.class,
                MultiPermanentChoiceContext.OwnPermanentCounterPlacementByPlayer.class,
                MultiPermanentChoiceContext.OpponentCreatureCounterPlacement.class,
                MultiPermanentChoiceContext.OwnPermanentCounterPlacementWithChosenReference.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        switch (context) {
            case MultiPermanentChoiceContext.OwnPermanentCounterPlacement ctx -> {
                Permanent target = firstChosen(gameData, permanentIds);
                if (target != null) {
                    simultaneousCounterSupport.putOn(gameData, entry, target, ctx.counterType(),
                            ctx.count());
                }
            }
            case MultiPermanentChoiceContext.OwnPermanentCounterPlacementOnChosenPermanents ctx -> {
                if (entry != null) {
                    List<ChoiceContext.PlannedCounters> counters = new ArrayList<>();
                    for (UUID permanentId : permanentIds) {
                        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
                        UUID controllerId = gameQueryService.findPermanentController(gameData, permanentId);
                        if (target != null && player.getId().equals(controllerId)
                                && predicateEvaluationService.matchesPermanentPredicate(
                                        gameData, target, ctx.permanentFilter())) {
                            counters.add(new ChoiceContext.PlannedCounters(permanentId, ctx.counterType(),
                                    ctx.count(), entry.getControllerId()));
                        }
                    }
                    simultaneousCounterSupport.put(gameData, entry, counters);
                }
            }
            case MultiPermanentChoiceContext.AnyPermanentCounterPlacement ctx -> {
                Permanent target = firstChosen(gameData, permanentIds);
                if (target != null) {
                    simultaneousCounterSupport.putOn(gameData, entry, target, ctx.counterType(),
                            ctx.count());
                }
            }
            case MultiPermanentChoiceContext.OwnPermanentCounterPlacementByPlayer ctx -> {
                Permanent target = firstChosen(gameData, permanentIds);
                if (target != null) {
                    simultaneousCounterSupport.putOn(gameData, entry, target, ctx.counterType(), ctx.count(),
                            ctx.placingPlayerId());
                }
            }
            case MultiPermanentChoiceContext.OpponentCreatureCounterPlacement ctx -> {
                if (!resolutionCostPaymentService.completeOpponentCreatureCounterPick(gameData, permanentIds, ctx)) {
                    return Epilogue.NONE;
                }
            }
            case MultiPermanentChoiceContext.OwnPermanentCounterPlacementWithChosenReference ctx -> {
                Permanent target = firstChosen(gameData, permanentIds);
                if (target != null) {
                    entry.setChosenPermanentId(target.getId());
                    simultaneousCounterSupport.putOn(gameData, entry, target, ctx.counterType(),
                            ctx.count());
                }
            }
            default -> throw new IllegalStateException("Not a counter placement choice: " + context);
        }
        // The permanent's controller may be ordering the counter replacements (CR 616.1).
        return gameData.interaction.isAwaitingInput() ? Epilogue.PUBLISH_STATE
                : Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }

    /**
     * The one chosen permanent, while an effect is parked to put the counters; {@code null} when none was chosen, it
     * has left the battlefield or nothing is parked.
     */
    private Permanent firstChosen(GameData gameData, List<UUID> permanentIds) {
        if (permanentIds.isEmpty() || gameData.pendingEffectResolutionEntry == null) {
            return null;
        }
        return gameQueryService.findPermanentById(gameData, permanentIds.getFirst());
    }
}
