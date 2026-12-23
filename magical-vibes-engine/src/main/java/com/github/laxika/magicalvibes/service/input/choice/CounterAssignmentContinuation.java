package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.LastKnownInformation;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.trigger.StackedDividedDamageTriggerService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The amount of counters (or damage) a division assigns to its next target, as a spell or ability is put on the stack
 * (CR 601.2d): a Saga chapter's counters or any other division. Each answer but the last asks for the next target's
 * amount ({@link Epilogue#PUBLISH_STATE}); the last, which must make the amounts add up to the total (or, for a division
 * that may leave some out, not exceed it), announces the division: on the parked chapter ability or triggered ability
 * as it goes on the stack, on a triggered ability already on the stack, to the cast session casting the spell (which
 * goes on by itself), or to the activation waiting on it, which is made again. An amount chosen as a number ({@code XValueChoice}) for a division comes here too.
 */
@Component
public class CounterAssignmentContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final ObjectProvider<TriggeredAbilityStackService> triggeredAbilityStackService;
    private final ObjectProvider<StackedDividedDamageTriggerService> stackedDividedDamageTriggerService;
    private final ObjectProvider<CastSessionService> castSessionService;
    private final ObjectProvider<PermanentRemovalService> permanentRemovalService;
    private final ObjectProvider<AbilityActivationPipeline> abilityActivationPipeline;

    /** The stack, cast-session and removal services are looked up when an answer comes: they depend on the input. */
    public CounterAssignmentContinuation(GameQueryService gameQueryService, GameLogService gameLogService,
                                         PlayerInputService playerInputService,
                                         ObjectProvider<TriggeredAbilityStackService> triggeredAbilityStackService,
                                         ObjectProvider<StackedDividedDamageTriggerService>
                                                 stackedDividedDamageTriggerService,
                                         ObjectProvider<CastSessionService> castSessionService,
                                         ObjectProvider<PermanentRemovalService> permanentRemovalService,
                                         ObjectProvider<AbilityActivationPipeline> abilityActivationPipeline) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.triggeredAbilityStackService = triggeredAbilityStackService;
        this.stackedDividedDamageTriggerService = stackedDividedDamageTriggerService;
        this.castSessionService = castSessionService;
        this.permanentRemovalService = permanentRemovalService;
        this.abilityActivationPipeline = abilityActivationPipeline;
    }

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.SagaChapterCounterAssignment.class,
                ChoiceContext.CounterDistributionAssignment.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        int chosen = Integer.parseInt(answer.key());
        switch (context) {
            case ChoiceContext.SagaChapterCounterAssignment saga -> {
                if (saga.nextTargetIndex() + 1 >= saga.targetIds().size()
                        && assignedWith(saga.assignments(), saga.targetIds().get(saga.nextTargetIndex()), chosen)
                        != saga.total()) {
                    throw new IllegalStateException("Counter assignments must total " + saga.total());
                }
            }
            case ChoiceContext.CounterDistributionAssignment distribution -> checkAssignment(distribution, chosen);
            default -> throw new IllegalStateException("Not a counter assignment: " + context);
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        int chosen = Integer.parseInt(answer.key());
        return switch (context) {
            case ChoiceContext.SagaChapterCounterAssignment saga -> assignSagaChapter(gameData, player, chosen, saga);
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
            return Epilogue.PUBLISH_STATE;
        }

        if (ctx.activation()) {
            abilityActivationPipeline.getObject().answer(gameData, player,
                    builder -> builder.damageAssignments(assignments));
            return Epilogue.NONE;
        }
        if (ctx.spellCast() instanceof PermanentChoiceContext.CastStepTargets castStep) {
            castSessionService.getObject().answerDivision(gameData, assignments, castStep);
            return Epilogue.NONE;
        }
        if (ctx.stackEntryId() != null) {
            stackedDividedDamageTriggerService.getObject().announceDivision(gameData, ctx.stackEntryId(), assignments);
            return Epilogue.MAY_THEN_AUTO_PASS;
        }
        // The ability the stack door parked for its targets and division goes on the stack through the door with the
        // targets and division announced (CR 601.2d via CR 603.3d).
        StackEntry announced = StackEntry.carrier(ctx.sourceCard(), ctx.controllerId(),
                ctx.sourceCard().getName() + "'s ability", new ArrayList<>(ctx.effects()), 0, null,
                ctx.sourcePermanentId(), assignments, null, List.of(),
                ctx.entryTargetIds() != null ? ctx.entryTargetIds() : ctx.targetIds());
        if (ctx.entryTargetGroupSizes() != null) {
            announced.setTargetGroupSizes(ctx.entryTargetGroupSizes());
        }
        Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        Permanent sourceSnapshot = null;
        if (source != null) {
            sourceSnapshot = new Permanent(source);
            sourceSnapshot.setCard(permanentRemovalService.getObject().snapshotEffectivePermanentCard(gameData, source));
            LastKnownInformation.recordPowerAndToughness(gameQueryService, gameData, sourceSnapshot, source);
            sourceSnapshot.setLastKnownColors(Set.copyOf(gameQueryService.getEffectiveColors(gameData, source)));
        }
        Permanent announcedSourceSnapshot = sourceSnapshot;
        triggeredAbilityStackService.getObject().finishParked(gameData, ctx.triggerRecord(), ctx.sourceCard(),
                parked -> {
                    parked.replaceEffectsToResolve(announced.getEffectsToResolve());
                    parked.adoptChosenTargets(announced);
                    if (announcedSourceSnapshot != null) {
                        parked.setSourcePermanentSnapshot(announcedSourceSnapshot);
                    }
                });
        gameLogService.append(gameData, GameLog.cardThen(ctx.sourceCard(),
                ctx.counterType() == null ? "'s damage division is set." : "'s counter distribution is set."));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue assignSagaChapter(GameData gameData, Player player, int chosen,
                                       ChoiceContext.SagaChapterCounterAssignment ctx) {
        Map<UUID, Integer> assignments = new LinkedHashMap<>(ctx.assignments());
        assignments.put(ctx.targetIds().get(ctx.nextTargetIndex()), chosen);
        int nextTargetIndex = ctx.nextTargetIndex() + 1;

        if (nextTargetIndex < ctx.targetIds().size()) {
            ChoiceContext.SagaChapterCounterAssignment next = new ChoiceContext.SagaChapterCounterAssignment(
                    ctx.sourceCard(), ctx.controllerId(), ctx.effects(), ctx.sourcePermanentId(),
                    ctx.chapterName(), ctx.counterType(), ctx.targetIds(), assignments, ctx.total(),
                    nextTargetIndex, ctx.triggerRecord());
            playerInputService.beginSagaChapterCounterAssignmentChoice(gameData, player.getId(), next);
            return Epilogue.PUBLISH_STATE;
        }

        // The chapter ability the stack door parked goes on the stack with its targets and its division announced.
        triggeredAbilityStackService.getObject().finishParked(gameData, ctx.triggerRecord(), entry -> {
            entry.setNonTargeting(false);
            entry.announceDamageAssignments(assignments);
            entry.setDeclaredTargetIds(ctx.targetIds());
        });
        gameLogService.append(gameData, GameLog.cardThen(ctx.sourceCard(),
                "'s chapter " + ctx.chapterName() + " counter distribution is set."));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /** The total the amounts come to once {@code chosen} is assigned to {@code targetId}. */
    private static int assignedWith(Map<UUID, Integer> assignments, UUID targetId, int chosen) {
        Map<UUID, Integer> withChosen = new LinkedHashMap<>(assignments);
        withChosen.put(targetId, chosen);
        return withChosen.values().stream().mapToInt(Integer::intValue).sum();
    }
}
