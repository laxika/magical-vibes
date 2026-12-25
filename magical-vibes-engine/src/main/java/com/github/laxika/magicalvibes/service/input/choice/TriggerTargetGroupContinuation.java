package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.trigger.StackedDividedDamageTriggerService;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A group of targets chosen for a triggered ability as it is put on the stack (CR 603.3d), or for one already there:
 * <ul>
 *   <li>the targets of one of an ability's instructions to choose any, which go on with its next choice;</li>
 *   <li>a Saga chapter's players, which finish the parked chapter ability, or the creatures its counters are
 *       distributed among, which then are;</li>
 *   <li>the targets of a divided-damage, divided-prevention or counter-distribution ability on the stack, which go on
 *       to the division.</li>
 * </ul>
 * How many are chosen is the record's {@link MultiPermanentChoiceContext#selectionCount(int) selection count}. The
 * Saga chapter's players and an ability's own targets end with {@link Epilogue#FINISH}; the others hand the answer to the trigger
 * machinery, which goes on by itself ({@link Epilogue#NONE}).
 */
@Component
public class TriggerTargetGroupContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final PlayerInputService playerInputService;
    private final TargetTriggers targetTriggers;
    private final ObjectProvider<TriggeredAbilityStackService> triggeredAbilityStackService;
    private final ObjectProvider<StackedDividedDamageTriggerService> stackedDividedDamageTriggerService;
    private final ObjectProvider<TriggerChoiceService> triggerChoiceService;

    public TriggerTargetGroupContinuation(PlayerInputService playerInputService, TargetTriggers targetTriggers,
                                          ObjectProvider<TriggeredAbilityStackService> triggeredAbilityStackService,
                                          ObjectProvider<StackedDividedDamageTriggerService>
                                                  stackedDividedDamageTriggerService,
                                          ObjectProvider<TriggerChoiceService> triggerChoiceService) {
        this.playerInputService = playerInputService;
        this.targetTriggers = targetTriggers;
        this.triggeredAbilityStackService = triggeredAbilityStackService;
        this.stackedDividedDamageTriggerService = stackedDividedDamageTriggerService;
        this.triggerChoiceService = triggerChoiceService;
    }

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.TriggerTargets.class,
                MultiPermanentChoiceContext.SagaChapterTargetSelection.class,
                MultiPermanentChoiceContext.SagaChapterCounterDistribution.class,
                MultiPermanentChoiceContext.StackedDividedDamageTargets.class);
    }

    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        if (context instanceof MultiPermanentChoiceContext.TriggerTargets targets) {
            triggerChoiceService.getObject().refusal(gameData, targets.pending().triggerRecord(), permanentIds)
                    .ifPresent(refusal -> {
                        throw new IllegalStateException(refusal.renderPublic());
                    });
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        switch (context) {
            case MultiPermanentChoiceContext.TriggerTargets ctx -> {
                triggerChoiceService.getObject().chooseTargets(gameData, ctx.pending().triggerRecord(), permanentIds);
                return Epilogue.FINISH;
            }
            case MultiPermanentChoiceContext.SagaChapterTargetSelection ctx -> {
                // The chapter ability the stack door parked goes on the stack with the players chosen (CR 603.3d).
                StackEntry entry = triggeredAbilityStackService.getObject().finishParked(gameData,
                        ctx.triggerRecord(), parked -> {
                            parked.setNonTargeting(false);
                            parked.chooseTargetIds(new ArrayList<>(permanentIds));
                        });
                targetTriggers.checkTargetChoiceTriggers(gameData, entry);
                return Epilogue.FINISH;
            }
            case MultiPermanentChoiceContext.SagaChapterCounterDistribution ctx ->
                    playerInputService.beginSagaChapterCounterAssignmentChoice(gameData, ctx.controllerId(),
                            new ChoiceContext.SagaChapterCounterAssignment(ctx.sourceCard(), ctx.controllerId(),
                                    ctx.effects(), ctx.sourcePermanentId(), ctx.chapterName(), ctx.counterType(),
                                    permanentIds, Map.of(), ctx.total(), 0, ctx.triggerRecord()));
            case MultiPermanentChoiceContext.StackedDividedDamageTargets ctx ->
                    stackedDividedDamageTriggerService.getObject().handleTargetsChosen(gameData, permanentIds, ctx);
            default -> throw new IllegalStateException("Not a trigger target group: " + context);
        }
        return Epilogue.NONE;
    }
}
