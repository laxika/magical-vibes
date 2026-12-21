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
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.input.choice.TriggerTargetQueueSupport;
import com.github.laxika.magicalvibes.service.input.choice.TriggerTargetQueueSupport.TriggerTargetQueue;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * What the answers to a triggered ability's target choices share between the single-permanent continuation
 * ({@code TriggerTargetChoiceContinuation}) and the multi-permanent choices: the message for a refused target, the
 * attack-trigger and multi-target enters queues that follow an answer, and the multi-permanent target answers
 * themselves, which end through their {@link Epilogue}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermanentChoiceTriggerHandlerService {

    private final GameLogService gameLogService;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final EffectResolutionService effectResolutionService;
    private final InputCompletionService inputCompletionService;
    private final ETBTokenTargetService etbTokenTargetService;
    private final TriggerTargetQueueSupport queueSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.target.TargetLegalityService targetLegalityService;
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
            String reason = targetLegalityService.playerUntargetableReason(
                    gameData, chosenId, att.controllerId(), att.sourceCard());
            if (reason != null) {
                return reason;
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

    /**
     * What follows an attack trigger's target choice: the next queued attack trigger target choice, then a queued
     * multi-target enters ability, then {@link Epilogue#MAY_THEN_AUTO_PASS}.
     */
    public Epilogue continueAfterAttackTrigger(GameData gameData) {
        return queueSupport.continueQueuedChoices(gameData, false, Epilogue.MAY_THEN_AUTO_PASS,
                TriggerTargetQueue.ATTACK_TRIGGER, TriggerTargetQueue.ETB_TOKEN_MULTI_TARGET);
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
        inputCompletionService.end(gameData, continueAfterAttackTrigger(gameData));
    }

    /**
     * Adds {@code chosenId} to the current target group of a multi-target ETB trigger, or ends the
     * group when it is {@code null}, then prompts for the next slot or puts the ability on the stack. Returns how the
     * answer ends: nothing when a prompt was begun, else the queues and epilogue that follow it.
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
            GameText targetName = queueSupport.targetDisplayName(gameData, chosenId);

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

        if (gameData.interaction.isAwaitingInput()) {
            return Epilogue.NONE;
        }

        if (etbMtt.resumePendingMayResolution()) {
            gameData.resolvedMayAccepted = true;
            if (gameData.pendingEffectResolutionEntry != null) {
                effectResolutionService.resolveEffectsFrom(
                        gameData, gameData.pendingEffectResolutionEntry, gameData.pendingEffectResolutionIndex);
            }
            return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
        }

        return queueSupport.continueQueuedChoices(gameData, true, Epilogue.MAY_THEN_AUTO_PASS,
                TriggerTargetQueue.ETB_SPELL_TARGET);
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
