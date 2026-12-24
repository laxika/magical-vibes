package com.github.laxika.magicalvibes.service.input.choice;

import org.springframework.beans.factory.ObjectProvider;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline;
import com.github.laxika.magicalvibes.service.combat.CombatDamageService;
import com.github.laxika.magicalvibes.service.combat.CombatResult;
import com.github.laxika.magicalvibes.service.effect.normalfx.PlannedCounterReplacementSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.SimultaneousCounterSupport;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The controller of a permanent getting some of the counters put at once picks which of the replacement effects that
 * modify them applies next (CR 616.1); once every order is chosen the counters are put and what they were for goes on.
 */
@Component
@RequiredArgsConstructor
public class PlannedCountersOrderContinuation implements ListChoiceContinuation<ChoiceContext.PlannedCountersOrder> {

    private final PlannedCounterReplacementSupport plannedCounterReplacementSupport;
    private final ProliferateContinuation proliferateContinuation;
    private final CounterChoiceContinuation counterChoiceContinuation;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final ObjectProvider<AbilityActivationPipeline> abilityActivationPipeline;
    private final ObjectProvider<CastSessionService> castSessionService;
    private final ObjectProvider<CombatDamageService> combatDamageService;
    private final ObjectProvider<TurnProgressionService> turnProgressionService;

    @Override
    public Set<Class<? extends ChoiceContext.PlannedCountersOrder>> contextTypes() {
        return Set.of(ChoiceContext.PlannedCountersOrder.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.PlannedCountersOrder order,
                          ListAnswer answer) {
        Optional<List<ChoiceContext.PlannedCounters>> counters =
                plannedCounterReplacementSupport.resolveOrder(gameData, order, answer.key());
        if (counters.isEmpty()) {
            return Epilogue.PUBLISH_STATE;
        }
        return switch (order.then()) {
            case ChoiceContext.AfterPlannedCounters.Proliferate proliferate ->
                    proliferateContinuation.putCountersAndGoOn(gameData, proliferate, counters.get());
            case ChoiceContext.AfterPlannedCounters.Resolution resolution -> {
                simultaneousCounterSupport.putReplaced(gameData, resolution, counters.get());
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS;
            }
            case ChoiceContext.AfterPlannedCounters.NextCounterChoice choice -> {
                simultaneousCounterSupport.putReplaced(gameData, choice.entry(), counters.get());
                yield counterChoiceContinuation.askNext(gameData, choice.answered());
            }
            case ChoiceContext.AfterPlannedCounters.ActivationCost ignored -> {
                // The affected player may be another one than the player who activates the ability.
                UUID payerId = gameData.pendingActivation.playerId();
                abilityActivationPipeline.getObject().answer(gameData,
                        new Player(payerId, gameData.playerIdToName.get(payerId)),
                        request -> request.costCounters(counters.get()));
                yield Epilogue.NONE;
            }
            case ChoiceContext.AfterPlannedCounters.CastCost cost -> {
                castSessionService.getObject().answerCostCounters(gameData, cost.cast(), counters.get());
                yield Epilogue.NONE;
            }
            case ChoiceContext.AfterPlannedCounters.CombatDamage ignored -> {
                CombatDamageService combat = combatDamageService.getObject();
                combat.putOrderedDamageCounters(gameData, counters.get());
                CombatResult result = combat.resolveCombatDamage(gameData);
                if (gameData.pendingEffectResolutionEntry != null) {
                    // Combat damage that used the stack was asked about as it resolved: that resolution goes on.
                    yield gameData.interaction.isAwaitingInput() ? Epilogue.PUBLISH_STATE
                            : Epilogue.SBA_MAY_THEN_AUTO_PASS;
                }
                turnProgressionService.getObject().handleCombatResult(result, gameData);
                yield Epilogue.NONE;
            }
        };
    }
}
