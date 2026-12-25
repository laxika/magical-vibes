package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.input.choice.ChosenTargetNames;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * What the answers to a triggered ability's target choices share between the single-permanent continuation
 * ({@code TriggerTargetChoiceContinuation}) and the multi-permanent choices: the message for a refused target, the
 * next slot of a multi-target enters ability, and the multi-permanent target answers themselves.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermanentChoiceTriggerHandlerService {

    private final GameLogService gameLogService;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final InputCompletionService inputCompletionService;
    private final ETBTokenTargetService etbTokenTargetService;
    private final ChosenTargetNames chosenTargetNames;
    private final TargetabilityService targetabilityService;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private TriggeredAbilityStackService triggeredAbilityStackService;

    /**
     * The message for a target answer that wasn't among the offered choices: when the answer is a player
     * the trigger's source can't target, the reason (protection, hexproof, ...) is reported. Otherwise the
     * declared target filter's own error message, when it has one, follows the "Invalid permanent" text.
     */
    public String rejectedChoiceMessage(GameData gameData, PermanentChoiceContext context, UUID chosenId) {
        if (context instanceof PermanentChoiceContext.AttackTriggerTarget att && gameData.playerIds.contains(chosenId)) {
            Optional<GameText> reason = targetabilityService.playerReason(gameData, chosenId,
                    targetabilityService.triggeredAbility(gameData, att.sourceCard(), att.sourcePermanentId(),
                            att.controllerId(), att.effects(), null));
            if (reason.isPresent()) {
                return reason.get().renderPublic();
            }
        }
        TargetFilter declaredFilter = context == null ? null : switch (context) {
            case PermanentChoiceContext.AttackTriggerTarget att -> triggeredAbilityQueueService.targetFilterOf(att);
            case PermanentChoiceContext.EntersTriggerTarget enters -> enters.targetFilter();
            case PermanentChoiceContext.ETBTokenMultiTargetTrigger multi ->
                    multi.currentGroupIndex() < multi.sourceCard().getTargetGroups().size()
                            ? multi.sourceCard().getTargetGroups().get(multi.currentGroupIndex()).getFilter()
                            : null;
            default -> null;
        };
        String restriction = null;
        if (declaredFilter instanceof com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter playerFilter
                && gameData.playerIds.contains(chosenId)) {
            // A player the trigger's own target restriction excludes (e.g. "target opponent").
            restriction = playerFilter.errorMessage();
        } else if (declaredFilter instanceof com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter permanentFilter
                && !gameData.playerIds.contains(chosenId)) {
            // A permanent the trigger's own target restriction excludes (e.g. "another nonland permanent").
            restriction = permanentFilter.errorMessage();
        }
        String message = "Invalid permanent: " + chosenId;
        return restriction == null ? message : message + ". " + restriction;
    }

    /** Finishes an attack trigger the stack door parked for several targets with {@code targetIds}. */
    public void handleAttackTrigger(GameData gameData, List<UUID> targetIds,
                                     MultiPermanentChoiceContext.AttackTriggerTargets context) {
        PermanentChoiceContext.AttackTriggerTarget att = context.pending();
        triggeredAbilityStackService.finishParked(gameData, att.triggerRecord(), entry -> {
            entry.replaceEffectsToResolve(att.effects());
            entry.setTargetId(null);
            entry.setNonTargeting(false);
            entry.chooseTargetIds(targetIds);
        });
        gameLogService.append(gameData, GameLog.builder().card(att.sourceCard()).text("'s ability targets "
                + targetIds.size() + " permanent" + (targetIds.size() == 1 ? "" : "s") + ".").build());
        inputCompletionService.finish(gameData);
    }

    /**
     * Adds {@code chosenId} to the current target group of a multi-target ETB trigger, or ends the
     * group when it is {@code null}, then prompts for the next slot or puts the ability on the stack. Returns how the
     * answer ends: nothing when a prompt was begun.
     */
    public Epilogue advanceETBTokenMultiTargetTrigger(GameData gameData,
                                                   PermanentChoiceContext.ETBTokenMultiTargetTrigger etbMtt,
                                                   UUID chosenId) {
        int groupIdx = etbMtt.currentGroupIndex();
        int chosenInGroup = etbMtt.chosenInCurrentGroup();
        boolean groupDone = chosenId == null;

        List<UUID> updatedChosen;
        int nextGroupIdx;
        int nextChosenInGroup;
        List<Integer> updatedGroupSizes = etbMtt.groupSizes();
        if (groupDone) {
            updatedChosen = etbMtt.chosenTargetsSoFar();
            nextGroupIdx = groupIdx + 1;
            nextChosenInGroup = 0;
            updatedGroupSizes = new ArrayList<>(updatedGroupSizes);
            updatedGroupSizes.add(chosenInGroup);
            log.info("Game {} - {} ETB multi-target trigger ended group {} after {} target(s)",
                    gameData.id, etbMtt.sourceCard().getName(), groupIdx, chosenInGroup);
        } else {
            updatedChosen = new ArrayList<>(etbMtt.chosenTargetsSoFar());
            updatedChosen.add(chosenId);
            nextGroupIdx = groupIdx;
            nextChosenInGroup = chosenInGroup + 1;
            GameText targetName = chosenTargetNames.of(gameData, chosenId);

            gameLogService.append(gameData, GameLog.builder().card(etbMtt.sourceCard())
                    .text("'s ETB ability — target " + (groupIdx + 1) + ": ").text(targetName).text(".").build());
            log.info("Game {} - {} ETB multi-target trigger chose {} (group {} slot {})",
                    gameData.id, etbMtt.sourceCard().getName(), targetName, groupIdx, chosenInGroup);
        }

        // Replace head of the queue with the advanced state; then let the processor decide
        // whether to prompt again (more slots / next group) or push the final ETB.
        gameData.pollPendingInteraction(PermanentChoiceContext.ETBTokenMultiTargetTrigger.class);
        gameData.queueInteractionFirst(etbMtt.withProgress(updatedChosen, nextGroupIdx, nextChosenInGroup,
                List.copyOf(updatedGroupSizes)));

        etbTokenTargetService.processNextETBTokenMultiTargetTrigger(gameData);

        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.FINISH;
    }

    /** Completes a multi-target enters ability's player target group with {@code targets}. */
    public void handleEtbPlayerTargetGroup(GameData gameData, List<UUID> targets,
            MultiPermanentChoiceContext.EtbPlayerTargetGroup context) {
        var pending = context.pending();
        List<UUID> chosen = new ArrayList<>(pending.chosenTargetsSoFar());
        chosen.addAll(targets);
        var completedGroup = pending.withProgress(chosen, pending.currentGroupIndex(),
                pending.chosenInCurrentGroup() + targets.size(), pending.groupSizes());
        inputCompletionService.end(gameData, advanceETBTokenMultiTargetTrigger(gameData, completedGroup, null));
    }

    /** Completes a multi-target enters ability's graveyard card target group with {@code targets} (none ends it). */
    public void handleEtbGraveyardCardTargetGroup(GameData gameData, List<UUID> targets,
            MultiPermanentChoiceContext.EtbGraveyardCardTargetGroup context) {
        var pending = context.pending();
        if (targets.isEmpty()) {
            inputCompletionService.end(gameData, advanceETBTokenMultiTargetTrigger(gameData, pending, null));
            return;
        }
        List<UUID> chosen = new ArrayList<>(pending.chosenTargetsSoFar());
        chosen.addAll(targets);
        var completedGroup = pending.withProgress(chosen, pending.currentGroupIndex(),
                pending.chosenInCurrentGroup() + targets.size(), pending.groupSizes());
        inputCompletionService.end(gameData, advanceETBTokenMultiTargetTrigger(gameData, completedGroup, null));
    }
}
