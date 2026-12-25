package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.WaitingTrigger;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.turn.StepTriggerService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Puts the triggered abilities that wait on the stack, before a player receives priority (CR 117.5, 603.3b). All that
 * wait once no state-based action is left to perform are one batch: each player in APNAP order chooses the modes and
 * targets of theirs, whatever kind of choice each is, and then their order. The abilities that triggered on another
 * ability triggering are the batch's second part, chosen and ordered the same way, above the first. Only then are
 * state-based actions checked
 * again (CR 704.3), and what triggered meanwhile, such as "whenever this becomes the target of an ability" and ward, is
 * the next batch, which goes above the whole one before it. This goes on until nothing waits.
 *
 * <p>The batch stays open ({@link GameData#triggerBatchOpen}) while a player is asked; whoever ends an answer calls
 * {@link #putWaitingTriggers} again, which goes on where it stopped.
 */
@Service
public class TriggerBatchService {

    /** More rounds than a game can need: each needs the choices of the round before to make an ability trigger. */
    private static final int MAX_ROUNDS = 100;

    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final ETBTokenTargetService etbTokenTargetService;
    private final StepTriggerService stepTriggerService;
    private final StackedModalTriggerService stackedModalTriggerService;
    private final StackedDividedDamageTriggerService stackedDividedDamageTriggerService;
    private final StateBasedActionService stateBasedActionService;
    private final PlayerInputService playerInputService;

    public TriggerBatchService(@Lazy TriggeredAbilityQueueService triggeredAbilityQueueService,
                               @Lazy ETBTokenTargetService etbTokenTargetService,
                               @Lazy StepTriggerService stepTriggerService,
                               @Lazy StackedModalTriggerService stackedModalTriggerService,
                               @Lazy StackedDividedDamageTriggerService stackedDividedDamageTriggerService,
                               @Lazy StateBasedActionService stateBasedActionService,
                               @Lazy PlayerInputService playerInputService) {
        this.triggeredAbilityQueueService = triggeredAbilityQueueService;
        this.etbTokenTargetService = etbTokenTargetService;
        this.stepTriggerService = stepTriggerService;
        this.stackedModalTriggerService = stackedModalTriggerService;
        this.stackedDividedDamageTriggerService = stackedDividedDamageTriggerService;
        this.stateBasedActionService = stateBasedActionService;
        this.playerInputService = playerInputService;
    }

    /**
     * Puts the waiting triggered abilities on the stack, or goes on doing so after an answer. The caller has just
     * checked state-based actions. Nothing goes there while a spell or ability resolves (CR 603.3, 704.4).
     *
     * @return whether a player is being asked something; when not, a player may receive priority
     */
    public boolean putWaitingTriggers(GameData gameData) {
        if (gameData.interaction.isAwaitingInput()) {
            return true;
        }
        if (gameData.isMidResolution() || gameData.status != GameStatus.RUNNING || gameData.waitingForSubgame
                || gameData.hasHeldMoves()) {
            return false;
        }
        for (int round = 0; round < MAX_ROUNDS; round++) {
            if (!gameData.triggerBatchOpen) {
                if (!gameData.hasWaitingTriggers()) {
                    return triggeredAbilityQueueService.beginGraveyardArrangement(gameData);
                }
                if (askWaitingMayAbility(gameData)) {
                    return true;
                }
                open(gameData);
            }
            do {
                if (askNextChoice(gameData) || triggeredAbilityQueueService.beginTriggerOrder(gameData)) {
                    return true;
                }
            } while (takeIntoBatch(gameData, true));
            gameData.triggerBatchOpen = false;
            stateBasedActionService.performStateBasedActions(gameData);
            if (gameData.interaction.isAwaitingInput()) {
                return true;
            }
            if (gameData.status != GameStatus.RUNNING || !gameData.hasWaitingTriggers()
                    || gameData.hasPendingInteractionBesidesTriggers()) {
                return false;
            }
        }
        throw new IllegalStateException("Triggered abilities keep triggering as they are put on the stack");
    }

    /** A "you may" still waiting belongs to what happened before the abilities go on the stack, so it is asked first. */
    private boolean askWaitingMayAbility(GameData gameData) {
        if (!gameData.pendingMayAbilities.isEmpty()) {
            playerInputService.processNextMayAbility(gameData);
        }
        return gameData.interaction.isAwaitingInput();
    }

    private static void open(GameData gameData) {
        gameData.triggerBatchOpen = true;
        takeIntoBatch(gameData, false);
    }

    /**
     * Makes the waiting abilities of one part the batch's: the abilities that triggered on another ability triggering
     * ({@code onAbilityTriggering}), once every other one is on the stack in its order, or those others (CR 603.3b).
     *
     * @return whether there were any
     */
    private static boolean takeIntoBatch(GameData gameData, boolean onAbilityTriggering) {
        boolean taken = false;
        for (StackEntry entry : gameData.stack) {
            if (entry.isUnorderedTrigger()) {
                taken |= takeIntoBatch(entry, onAbilityTriggering);
            }
        }
        for (PendingInteraction pending : gameData.pendingInteractions) {
            if (pending instanceof WaitingTrigger trigger && trigger.triggerRecord() != null) {
                taken |= takeIntoBatch(trigger.triggerRecord(), onAbilityTriggering);
            }
        }
        return taken;
    }

    private static boolean takeIntoBatch(StackEntry trigger, boolean onAbilityTriggering) {
        if (trigger.isInTriggerBatch() || trigger.isTriggeredByAbilityTriggering() != onAbilityTriggering) {
            return false;
        }
        trigger.setInTriggerBatch(true);
        return true;
    }

    /** Asks the next mode or target of the batch, in APNAP order; an ability with nothing legal to choose is removed. */
    private boolean askNextChoice(GameData gameData) {
        for (UUID playerId : TriggeredAbilityQueueService.apnapOrder(gameData)) {
            if (stackedModalTriggerService.announceNextMode(gameData, entry -> isBatchTriggerOf(entry, playerId))
                    || stackedDividedDamageTriggerService.announceNextDivision(gameData,
                    entry -> isBatchTriggerOf(entry, playerId))) {
                return true;
            }
            WaitingTrigger next;
            while ((next = nextWaiting(gameData, playerId)) != null) {
                beginChoice(gameData, next);
                if (gameData.interaction.isAwaitingInput()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isBatchTriggerOf(StackEntry entry, UUID playerId) {
        return entry.isInTriggerBatch() && entry.isUnorderedTrigger() && playerId.equals(entry.getControllerId());
    }

    private static WaitingTrigger nextWaiting(GameData gameData, UUID playerId) {
        for (PendingInteraction pending : gameData.pendingInteractions) {
            if (pending instanceof WaitingTrigger trigger && trigger.isInTriggerBatch()
                    && playerId.equals(trigger.controllerId())) {
                return trigger;
            }
        }
        return null;
    }

    /**
     * Takes one step with {@code trigger}: it is asked, put on the stack or removed (CR 603.3d), or it waits with its
     * next group of targets. Each kind's method takes the first of its kind, so {@code trigger} is moved there.
     */
    private void beginChoice(GameData gameData, WaitingTrigger trigger) {
        PendingInteraction pending = (PendingInteraction) trigger;
        gameData.pendingInteractions.removeFirstOccurrence(pending);
        gameData.pendingInteractions.addFirst(pending);
        switch (trigger) {
            case PermanentChoiceContext.TriggeredModalTrigger ignored ->
                    triggeredAbilityQueueService.processNextTriggeredModalTrigger(gameData);
            case PermanentChoiceContext.AttackTriggerTarget ignored ->
                    triggeredAbilityQueueService.processNextAttackTriggerTarget(gameData);
            case PermanentChoiceContext.EntersTriggerTarget ignored ->
                    triggeredAbilityQueueService.processNextEntersTriggerTarget(gameData);
            case PermanentChoiceContext.ETBSpellTargetTrigger ignored ->
                    etbTokenTargetService.processNextETBSpellTargetTrigger(gameData);
            case PermanentChoiceContext.ETBTokenMultiTargetTrigger ignored ->
                    etbTokenTargetService.processNextETBTokenMultiTargetTrigger(gameData);
            case PermanentChoiceContext.SpellGraveyardTargetTrigger ignored ->
                    triggeredAbilityQueueService.processNextSpellGraveyardTargetTrigger(gameData);
            case PermanentChoiceContext.PucasMischiefOwnTarget ignored ->
                    stepTriggerService.processNextPucasMischiefTarget(gameData);
            case PermanentChoiceContext.SagaChapterTarget ignored ->
                    triggeredAbilityQueueService.processNextSagaChapterTarget(gameData);
            case PermanentChoiceContext.SagaChapterPlayerTarget ignored ->
                    triggeredAbilityQueueService.processNextSagaChapterPlayerTarget(gameData);
            case PermanentChoiceContext.SagaChapterGraveyardTarget ignored ->
                    triggeredAbilityQueueService.processNextSagaChapterGraveyardTarget(gameData);
            default -> throw new IllegalStateException("No choice begins for " + trigger);
        }
    }
}
