package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.trigger.StackedDividedDamageTriggerService;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The amount of counters (or damage) a division assigns to its next target, as a spell or ability is put on the stack
 * (CR 601.2d). Each answer but the last asks for the next target's amount ({@link Epilogue#NEXT_PROMPT}); the last,
 * which must make the amounts add up to the total (or, for a division that may leave some out, not exceed it),
 * announces the division: on the parked triggered ability as it goes on the stack, on a triggered ability already on
 * the stack, to the cast session casting the spell (which goes on by itself), or to the activation waiting on it, which
 * is made again. An amount chosen as a number ({@code XValueChoice}) for a division comes here too.
 */
@Component
public class CounterAssignmentContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final ObjectProvider<TriggerChoiceService> triggerChoiceService;
    private final ObjectProvider<StackedDividedDamageTriggerService> stackedDividedDamageTriggerService;
    private final ObjectProvider<CastSessionService> castSessionService;
    private final ObjectProvider<AbilityActivationPipeline> abilityActivationPipeline;

    /** The stack and cast-session services are looked up when an answer comes: they depend on the input. */
    public CounterAssignmentContinuation(GameLogService gameLogService,
                                         PlayerInputService playerInputService,
                                         ObjectProvider<TriggerChoiceService> triggerChoiceService,
                                         ObjectProvider<StackedDividedDamageTriggerService>
                                                 stackedDividedDamageTriggerService,
                                         ObjectProvider<CastSessionService> castSessionService,
                                         ObjectProvider<AbilityActivationPipeline> abilityActivationPipeline) {
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.triggerChoiceService = triggerChoiceService;
        this.stackedDividedDamageTriggerService = stackedDividedDamageTriggerService;
        this.castSessionService = castSessionService;
        this.abilityActivationPipeline = abilityActivationPipeline;
    }

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.CounterDistributionAssignment.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        int chosen = Integer.parseInt(answer.key());
        switch (context) {
            case ChoiceContext.CounterDistributionAssignment distribution -> checkAssignment(distribution, chosen);
            default -> throw new IllegalStateException("Not a counter assignment: " + context);
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        int chosen = Integer.parseInt(answer.key());
        return switch (context) {
            case ChoiceContext.CounterDistributionAssignment distribution ->
                    assign(gameData, player, chosen, distribution);
            default -> throw new IllegalStateException("Not a counter assignment: " + context);
        };
    }

    /**
     * Refuses {@code chosen} for the last target of {@code ctx} unless the amounts then total the division's total (or,
     * when it may leave some out, are between one and the total). Changes nothing.
     */
    public void checkAssignment(ChoiceContext.CounterDistributionAssignment ctx, int chosen) {
        if (ctx.nextTargetIndex() + 1 < ctx.targetIds().size()) {
            return;
        }
        int assigned = assignedWith(ctx.assignments(), ctx.targetIds().get(ctx.nextTargetIndex()), chosen);
        if (ctx.allowsPartialDistribution()
                ? assigned <= 0 || assigned > ctx.total()
                : assigned != ctx.total()) {
            throw new IllegalStateException(ctx.allowsPartialDistribution()
                    ? "Counter assignments must not exceed " + ctx.total()
                    : "Counter assignments must total " + ctx.total());
        }
    }

    /**
     * Records {@code chosen}, already {@linkplain #checkAssignment checked}, for the next target of the division
     * {@code ctx}, the prompt already cleared, and asks for the next target's amount or announces the division.
     */
    public Epilogue assign(GameData gameData, Player player, int chosen,
                           ChoiceContext.CounterDistributionAssignment ctx) {
        Map<UUID, Integer> assignments = new LinkedHashMap<>(ctx.assignments());
        assignments.put(ctx.targetIds().get(ctx.nextTargetIndex()), chosen);
        int nextTargetIndex = ctx.nextTargetIndex() + 1;

        if (nextTargetIndex < ctx.targetIds().size()) {
            ChoiceContext.CounterDistributionAssignment next = ctx.withProgress(assignments, nextTargetIndex);
            playerInputService.beginCounterDistributionAssignmentChoice(gameData, player.getId(), next);
            return Epilogue.NEXT_PROMPT;
        }

        switch (ctx.divided()) {
            case ChoiceContext.CounterDistributionAssignment.Activation activation -> {
                abilityActivationPipeline.getObject().answer(gameData, player,
                        builder -> builder.damageAssignments(assignments));
                return Epilogue.NONE;
            }
            case ChoiceContext.CounterDistributionAssignment.Spell spell -> {
                castSessionService.getObject().answerDivision(gameData, assignments, spell.cast());
                return Epilogue.NONE;
            }
            case ChoiceContext.CounterDistributionAssignment.AbilityOnStack ability -> {
                stackedDividedDamageTriggerService.getObject().announceDivision(gameData, ability.stackEntryId(),
                        assignments);
                return Epilogue.FINISH;
            }
            case ChoiceContext.CounterDistributionAssignment.ParkedAbility(StackEntry trigger) -> {
                triggerChoiceService.getObject().finish(gameData, trigger, assignments);
                gameLogService.append(gameData, GameLog.cardThen(trigger.getCard(),
                        ctx.counterType() == null ? "'s damage division is set." : "'s counter distribution is set."));
                return Epilogue.FINISH;
            }
        }
    }

    /** The total the amounts come to once {@code chosen} is assigned to {@code targetId}. */
    private static int assignedWith(Map<UUID, Integer> assignments, UUID targetId, int chosen) {
        Map<UUID, Integer> withChosen = new LinkedHashMap<>(assignments);
        withChosen.put(targetId, chosen);
        return withChosen.values().stream().mapToInt(Integer::intValue).sum();
    }
}
