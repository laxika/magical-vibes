package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.trigger.StackedDividedDamageTriggerService;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A group of targets chosen for a triggered ability as it is put on the stack (CR 603.3d), or for one already there:
 * <ul>
 *   <li>the targets of one of an ability's instructions to choose any, which go on with its next choice;</li>
 *   <li>the targets of a divided-damage, divided-prevention or counter-distribution ability on the stack, which go on
 *       to the division.</li>
 * </ul>
 * How many are chosen is the record's {@link MultiPermanentChoiceContext#selectionCount(int) selection count}. An
 * ability's own targets end with {@link Epilogue#FINISH}; the others hand the answer to the trigger machinery, which goes
 * on by itself ({@link Epilogue#NONE}).
 */
@Component
public class TriggerTargetGroupContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final ObjectProvider<StackedDividedDamageTriggerService> stackedDividedDamageTriggerService;
    private final ObjectProvider<TriggerChoiceService> triggerChoiceService;

    public TriggerTargetGroupContinuation(ObjectProvider<StackedDividedDamageTriggerService>
                                                  stackedDividedDamageTriggerService,
                                          ObjectProvider<TriggerChoiceService> triggerChoiceService) {
        this.stackedDividedDamageTriggerService = stackedDividedDamageTriggerService;
        this.triggerChoiceService = triggerChoiceService;
    }

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.TriggerTargets.class,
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
            case MultiPermanentChoiceContext.StackedDividedDamageTargets ctx ->
                    stackedDividedDamageTriggerService.getObject().handleTargetsChosen(gameData, permanentIds, ctx);
            default -> throw new IllegalStateException("Not a trigger target group: " + context);
        }
        return Epilogue.NONE;
    }
}
