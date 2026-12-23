package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.WarpWorldService;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.StackResolutionService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.ObjectProvider;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;

/**
 * Shared completion logic for input handler services.
 *
 * <p>Most input handlers end with the same epilogue: process the next pending
 * may ability, check whether further input is needed, and if not, let auto-pass
 * advance to its stable observation point before recording a state invalidation.
 * This service extracts those repeated patterns into reusable methods.
 *
 * <p>When an effect begins an interaction in the middle of a resolution, {@code EffectResolutionService} parks the
 * stack entry in {@code GameData.pendingEffectResolutionEntry}. The handler that completes the interaction must end
 * through an epilogue of this service, which is the only code that resumes the parked entry correctly: it presents
 * queued may abilities first, resumes the entry (and each resolution it was nested in), stops when the resumed
 * effects open a new prompt or the game has finished, and only then clears the priority passes, auto-passes and
 * invalidates the player views. A handler that calls {@code resolveAutoPass} itself leaves the entry parked: the
 * rest of the spell's effects never happen and {@code GameData.deferPlayerLossCheck} stays set, so no player can
 * lose. A handler that resumes the entry before the epilogue does so through {@link #resumeParkedResolutionThen}
 * (or {@link #resumeParkedResolutionThenAskQueuedMay}), never by calling {@code resolveEffectsFrom} itself. The one
 * exception is {@link #sbaThenAutoPassWithoutResumingParkedResolution}. {@code InputHandlerEpilogueRatchetTest} allows
 * no direct {@code resolveAutoPass} or {@code resolveEffectsFrom} call in the input-answering packages, and
 * {@code BaseCardTest} fails any card test that ends, not at a prompt, with an entry still parked.
 */
@Service
@RequiredArgsConstructor
public class InputCompletionService {
    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.input.choice.ManaChoiceSupport manaChoiceSupport;
    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.DrainTargetPlayersLandManaEffectHandler
            landManaDrainHandler;
    @Autowired private com.github.laxika.magicalvibes.service.CommanderZoneMoveService commanderZoneMoves;
    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.CloneService cloneService;
    @Autowired @Lazy
    private LibraryChoiceHandlerService libraryChoiceHandlerService;
    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.EachPlayerMayPutCardFromHandToBattlefieldSupport
            eachPlayerMayPutSupport;
    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.ExileTopCardMayPutPermanentSupport
            exileTopCardMayPutSupport;


    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final PlayerInputService playerInputService;
    private final GameMutationCoordinator mutationCoordinator;
    private final TurnProgressionService turnProgressionService;
    private final StateBasedActionService stateBasedActionService;
    private final EffectResolutionService effectResolutionService;
    @Autowired
    private InteractionHandlerRegistry interactionHandlerRegistry;
    @Autowired
    private ObjectProvider<StackResolutionService> stackResolutionService;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.entryfx.LoseLifeEqualToLifeTotalAsEntersEffectHandler
            loseLifeAsEntersHandler;
    @Autowired
    @Lazy
    private WarpWorldService warpWorldService;
    @Autowired
    @Lazy
    private DrawService drawService;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport damageSupport;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.GameOutcomeService gameOutcomeService;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.PermanentAuctionService permanentAuctionService;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService permanentRemovalService;
    @Autowired
    @Lazy
    private PermanentChoiceHandlerService permanentChoiceHandlerService;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport copySupport;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.TokenCopySupport tokenCopySupport;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.MulliganService mulliganService;

    /**
     * Ends an answered choice the way its continuation named: runs the epilogue {@code epilogue} stands for, or
     * nothing for {@link Epilogue#NONE}.
     */
    public void end(GameData gameData, Epilogue epilogue) {
        switch (epilogue) {
            case MAY_THEN_AUTO_PASS -> processMayAbilitiesThenAutoPass(gameData);
            case MAY_THEN_AUTO_PASS_KEEPING_PASSES -> processMayAbilitiesThenAutoPassPreservingPriority(gameData);
            case SBA_MAY_THEN_AUTO_PASS -> sbaProcessMayAbilitiesThenAutoPass(gameData);
            case SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES -> sbaProcessMayAbilitiesThenAutoPassPreservingPriority(gameData);
            case PUBLISH_STATE -> publishStateAfterInput(gameData);
            case WITHOUT_RESUMING_PARKED -> sbaThenAutoPassWithoutResumingParkedResolution(gameData);
            case DEATH_REPLAY_OR_SBA -> completeDeathReplayOrSba(gameData);
            case START_GAME -> continueStartGameAfterChoice(gameData);
            case NONE -> {
            }
        }
    }

    /**
     * Resumes the resolution parked for the answer just completed ({@link GameData#pendingEffectResolutionEntry}, from
     * its {@link GameData#pendingEffectResolutionIndex}) at once, then ends through {@code epilogue} unless the resumed
     * effects opened a prompt. With nothing parked it only ends. {@link Epilogue#NONE} makes it a bare resume, for a
     * caller that names its ending itself.
     *
     * <p>This is how an answer that finishes the effect it was asked for goes on with the rest of that spell or
     * ability before anything else: unlike ending through the epilogue alone, it doesn't first present queued may
     * abilities or the other queued work the epilogue checks before it resumes. Each caller keeps the order it had
     * when it resumed the entry itself; whether a given answer should instead wait for the epilogue is a question
     * about when triggered abilities and queued choices are dealt with (CR 603.3), answered per answer.
     */
    public void resumeParkedResolutionThen(GameData gameData, Epilogue epilogue) {
        resumeParkedResolution(gameData);
        if (!gameData.interaction.isAwaitingInput()) {
            end(gameData, epilogue);
        }
    }

    /**
     * {@link #resumeParkedResolutionThen}, except that a "you may" waiting once the resumed effects stop is asked at
     * once instead of ending through {@code epilogue} (a discard's resumed "counter unless that player pays", Frightful
     * Delusion; the may abilities a finished library search's resumed effects queued).
     */
    public void resumeParkedResolutionThenAskQueuedMay(GameData gameData, Epilogue epilogue) {
        resumeParkedResolution(gameData);
        if (gameData.interaction.isAwaitingInput()) {
            return;
        }
        if (!gameData.pendingMayAbilities.isEmpty()) {
            playerInputService.processNextMayAbility(gameData);
            return;
        }
        end(gameData, epilogue);
    }

    /** Resolves the rest of the parked resolution, if one is parked, from the index it resumes at. */
    private void resumeParkedResolution(GameData gameData) {
        StackEntry parked = gameData.pendingEffectResolutionEntry;
        if (parked != null) {
            resumeResolution(gameData, parked);
        }
    }

    /**
     * Resolves the rest of {@code parked}, the parked resolution, from the index it resumes at. A mana ability that
     * finishes has added all its mana, so the abilities its permanent's tap triggered go on (CR 106.12a).
     */
    private void resumeResolution(GameData gameData, StackEntry parked) {
        effectResolutionService.resolveEffectsFrom(gameData, parked, gameData.pendingEffectResolutionIndex);
        if (parked.isManaAbility() && gameData.pendingEffectResolutionEntry != parked) {
            manaChoiceSupport.finishManaAbilityResolvedInSteps(gameData, parked);
        }
    }

    /**
     * Ends an answer given while the game starts, before the first turn (a pregame "as the game begins" choice such
     * as a Legacy word, a Secret Mission or a pregame creature type): asks the next queued pregame "you may", and when
     * nothing more is asked or awaited, goes on starting the game. A pregame answer has no resolution to resume and no
     * priority to pass.
     */
    public void continueStartGameAfterChoice(GameData gameData) {
        playerInputService.processNextMayAbility(gameData);
        if (gameData.pendingMayAbilities.isEmpty() && !gameData.interaction.isAwaitingInput()) {
            mulliganService.continueStartGame(gameData);
        }
    }

    /**
     * Ends an answer to a death or destruction replacement question: when an effect or a choice answer stopped to ask
     * it (CR 616.1) and no other such question is asked before it goes on, completes that effect or answer again;
     * otherwise {@link #sbaProcessMayAbilitiesThenAutoPass}.
     */
    public void completeDeathReplayOrSba(GameData gameData) {
        if (gameData.pendingDeathReplacementChoiceReplay != null
                && !permanentRemovalService.awaitsDeathReplacementChoiceBeforeRerun(gameData)) {
            permanentChoiceHandlerService.completeChoiceAgainAfterDeathReplacements(gameData);
            return;
        }
        sbaProcessMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Process the next pending may ability (if any). If the queue is drained and
     * no further input is needed, clear priority passes, resolve auto-pass, and
     * invalidate player views at the resulting stable point.
     *
     * <p>This is the most common completion pattern, used by may-ability handlers,
     * penalty-choice handlers, and misc input handlers.
     */
    public void processMayAbilitiesThenAutoPass(GameData gameData) {
        processMayAbilitiesThenAutoPass(gameData, true);
    }

    /**
     * The common completion epilogue without clearing existing priority passes.
     *
     * <p>This preserves the legacy semantics of handlers that previously resumed a
     * parked resolution and called auto-pass directly.
     */
    public void processMayAbilitiesThenAutoPassPreservingPriority(GameData gameData) {
        processMayAbilitiesThenAutoPass(gameData, false);
    }

    private void processMayAbilitiesThenAutoPass(GameData gameData, boolean clearPriorityPasses) {
        // A stopped choice completion can be redone only up to its own removal (CR 616.1) or its own first
        // coin flip; whatever this epilogue goes on to do is not part of it.
        gameData.deathReplacementsCanRerunEffect = false;
        gameData.coinFlipChoicesCanRerunEffect = false;
        if (gameData.waitingForSubgame) return;
        if (gameData.status == GameStatus.FINISHED) return;
        if (gameData.interaction.isAwaitingInput()) return;
        // Every way a copy's "choose new targets" decision ends reaches this epilogue; a copy whose
        // targets are now decided goes onto the stack here (CR 707.10c).
        if (copySupport != null) {
            copySupport.commitDecidedStagedCopies(gameData);
            if (gameData.interaction.isAwaitingInput()) return;
        }
        if (resumeSuspendedInteraction(gameData)) return;
        if (commanderZoneMoves != null && commanderZoneMoves.beginPending(gameData)) return;
        if (cloneService != null && cloneService.beginNextQueuedEntryCopyChoice(gameData)) return;
        // The rest of an entry batch is asked its as-enters choices before the resolution goes on (CR 614.12).
        if (battlefieldEntryBatchSupport != null && battlefieldEntryBatchSupport.continueAsEntersChoices(gameData)) {
            return;
        }
        if (libraryChoiceHandlerService != null && gameData.pendingEntryCopyChoices.isEmpty()
                && libraryChoiceHandlerService.resumeLibraryRevealRemainder(gameData)) return;
        var queuedMergedOrder = gameData.pendingInteractions.stream()
                .filter(pending -> pending instanceof PendingInteraction.LibraryReorder order
                        && order.destinationZone() != null)
                .findFirst().orElse(null);
        if (queuedMergedOrder != null) {
            gameData.pendingInteractions.removeFirstOccurrence(queuedMergedOrder);
            interactionHandlerRegistry.begin(gameData, queuedMergedOrder);
            return;
        }
        // Cards waiting to be ordered for the bottom of a library are out of it until then, so they are ordered as part
        // of the resolution, whatever is on the stack (CR 401.4). Warp World orders its own once its Auras are placed.
        if (!gameData.pendingLibraryBottomReorders.isEmpty() && gameData.warpWorldOperation.sourceName == null) {
            warpWorldService.beginNextPendingLibraryBottomReorder(gameData);
            if (gameData.interaction.isAwaitingInput()) return;
        }
        var queuedManaChoice = gameData.pendingInteractions.stream()
                .filter(pending -> pending instanceof PendingInteraction.ColorChoice choice
                        && !(choice.context() instanceof ChoiceContext.RegenerationShieldChoice))
                .findFirst().orElse(null);
        if (queuedManaChoice != null) {
            gameData.pendingInteractions.removeFirstOccurrence(queuedManaChoice);
            interactionHandlerRegistry.begin(gameData, queuedManaChoice);
            return;
        }
        var pendingDrain = gameData.pollPendingInteraction(PendingInteraction.LandManaDrainContinuation.class);
        if (pendingDrain != null) {
            landManaDrainHandler.continueDrain(gameData, pendingDrain.entry(), pendingDrain.playerId(),
                    pendingDrain.remainingLandIds(),
                    pendingDrain.delayedColorless());
            if (gameData.interaction.isAwaitingInput()) return;
        }
        var putContinuation = gameData.pendingEachPlayerPutContinuation;
        if (putContinuation != null) {
            gameData.pendingEachPlayerPutContinuation = null;
            eachPlayerMayPutSupport.beginNextChoice(gameData, putContinuation.remainingPlayerIds(),
                    putContinuation.chosenCardIds(), putContinuation.effect(), putContinuation.cardName(),
                    putContinuation.cardPutThisRound(), putContinuation.startingPlayerId());
            if (gameData.interaction.isAwaitingInput()) return;
        }
        var exileTopRepeat = gameData.pendingExileTopCardRepeat;
        if (exileTopRepeat != null) {
            gameData.pendingExileTopCardRepeat = null;
            exileTopCardMayPutSupport.exileTopCardAndPromptIfPermanent(gameData, exileTopRepeat.controllerId(),
                    exileTopRepeat.sourceName());
            if (gameData.interaction.isAwaitingInput()) return;
        }
        if (gameData.pendingInteractions.stream().anyMatch(pending ->
                pending instanceof PendingInteraction.ColorChoice choice
                        && choice.context() instanceof ChoiceContext.RegenerationShieldChoice)) {
            stateBasedActionService.performStateBasedActions(gameData);
            if (gameData.interaction.isAwaitingInput()) return;
        }
        if (gameData.pendingAuctionNext != null) {
            permanentAuctionService.resumeAuction(gameData);
            if (gameData.interaction.isAwaitingInput()) return;
        }
        if (!gameData.pendingCardDraws.isEmpty()) {
            drawService.resumePendingCardDraws(gameData);
            if (commanderZoneMoves != null && commanderZoneMoves.beginPending(gameData)) return;
            if (gameData.status == GameStatus.FINISHED) return;
            if (gameData.interaction.isAwaitingInput()) return;
        }
        if (tokenCopySupport != null && !gameData.deferredTokenCopyCreations.isEmpty()) {
            // Token copies the resolving effect went on to create while an earlier creation waited for a
            // first-token-creation answer are created once it is done, before the resolution goes on.
            tokenCopySupport.createDeferredTokenCopies(gameData);
            if (gameData.status == GameStatus.FINISHED || gameData.interaction.isAwaitingInput()) return;
        }
        playerInputService.processNextMayAbility(gameData);
        if (!gameData.pendingReplacementEvents.isEmpty() && gameData.pendingMayAbilities.isEmpty()
                && !gameData.interaction.isAwaitingInput()) {
            // Damage that waited for an earlier replacement decision is dealt before the resolving
            // spell or ability goes on, in the order it became due.
            damageSupport.drainPendingPlayerDamage(gameData);
            if (gameData.status == GameStatus.FINISHED || gameData.interaction.isAwaitingInput()) return;
            if (!gameData.pendingMayAbilities.isEmpty()) {
                playerInputService.processNextMayAbility(gameData);
                return;
            }
        }
        if (gameData.pendingMayAbilities.isEmpty() && !gameData.interaction.isAwaitingInput()) {
            StackEntry pendingAuraEntry = gameData.interaction.consumePendingAuraResolutionEntry();
            if (pendingAuraEntry != null) {
                stackResolutionService.getObject().completeDeferredAuraResolution(gameData, pendingAuraEntry);
            }

            // Resume resolving remaining effects on the same spell/ability
            // (e.g. Ponder: after "you may shuffle" resolves, continue with "draw a card")
            // A nested resolution that finishes hands back the one it was nested in
            // (EffectResolutionService.resolveNestedInParkedResolution), which resumes in turn.
            while (gameData.pendingEffectResolutionEntry != null) {
                StackEntry resumed = gameData.pendingEffectResolutionEntry;
                resumeResolution(gameData, resumed);
                if (gameData.waitingForSubgame) return;
                if (gameData.pendingEffectResolutionEntry == resumed
                        || !gameData.pendingMayAbilities.isEmpty() || gameData.interaction.isAwaitingInput()) {
                    break;
                }
                // A draw replacement's effects are completed before the sequence of draws it interrupted goes on,
                // and those draws before the resolution the draws were part of (CR 121.6b).
                if (resumed.isDrawReplacement() && !gameData.pendingCardDraws.isEmpty()) {
                    drawService.resumePendingCardDraws(gameData);
                    if (gameData.status == GameStatus.FINISHED) return;
                    if (!gameData.pendingMayAbilities.isEmpty() || gameData.interaction.isAwaitingInput()) {
                        break;
                    }
                }
            }

            if (!gameData.pendingMayAbilities.isEmpty() || gameData.interaction.isAwaitingInput()) {
                // resolveEffectsFrom may have queued new may-abilities — present the next one
                if (!gameData.interaction.isAwaitingInput() && !gameData.pendingMayAbilities.isEmpty()) {
                    playerInputService.processNextMayAbility(gameData);
                }
                return;
            }

            if (gameData.pendingEffectResolutionEntry == null && resumeWordOfCommandIfReady(gameData)) {
                if (!gameData.pendingMayAbilities.isEmpty() || gameData.interaction.isAwaitingInput()) {
                    if (!gameData.interaction.isAwaitingInput() && !gameData.pendingMayAbilities.isEmpty()) {
                        playerInputService.processNextMayAbility(gameData);
                    }
                    return;
                }
            }

            if (gameData.status == GameStatus.FINISHED) {
                return;
            }
            if (gameData.pendingEffectResolutionEntry == null) {
                PendingInteraction.PermanentChoice reflexiveTarget = gameData
                        .pollPendingInteraction(PendingInteraction.PermanentChoice.class);
                if (reflexiveTarget != null) {
                    interactionHandlerRegistry.begin(gameData, reflexiveTarget);
                    return;
                }
            }
            if (gameData.pendingEffectResolutionEntry == null && triggeredAbilityQueueService != null) {
                // An ability a resolution finished by this answer made ("when you do", CR 603.12) has its mode and
                // targets chosen at the stack door before anyone gets priority (CR 603.3c, 603.3d).
                triggeredAbilityQueueService.beginStackDoorChoices(gameData);
                if (gameData.interaction.isAwaitingInput()) {
                    return;
                }
            }
            if (gameData.stack.isEmpty() && !gameData.pendingLibraryBottomReorders.isEmpty()) {
                warpWorldService.beginNextPendingLibraryBottomReorder(gameData);
                if (gameData.interaction.isAwaitingInput()) {
                    return;
                }
            }
            if (clearPriorityPasses) {
                gameData.priorityPassedBy.clear();
            }
            turnProgressionService.resolveAutoPass(gameData);
            publishStateAfterInput(gameData);
        }
    }

    /**
     * Returns to the interaction a just-answered nested prompt was opened under (a mana ability
     * activated while paying a cost, CR 605.3a). Nothing else continues: the game is still in the
     * middle of that outer decision, so no state-based actions, queued work or auto-pass run. A mana
     * ability that asked the answered question as it resolved through steps finishes first, whether
     * or not a prompt waits under it: it resolves at once (CR 605.3b), so its mana is there before the
     * payment it was activated for is asked again; one that asks again stops the epilogue here, and a "you may" it
     * queued is asked before the interaction it was activated under returns.
     */
    private boolean resumeSuspendedInteraction(GameData gameData) {
        if (gameData.status == GameStatus.FINISHED || gameData.interaction.isAwaitingInput()) {
            return false;
        }
        if (!finishParkedManaAbility(gameData)) {
            publishStateAfterInput(gameData);
            return true;
        }
        if (!gameData.interaction.hasSuspendedInteraction()) {
            return false;
        }
        if (parkedManaAbilityAwaitsItsOwnMayAbility(gameData)) {
            playerInputService.processNextMayAbility(gameData);
            publishStateAfterInput(gameData);
            return true;
        }
        if (!interactionHandlerRegistry.resumeSuspended(gameData)) {
            return false;
        }
        publishStateAfterInput(gameData);
        return true;
    }

    /**
     * Resumes the mana ability parked for an answer ({@code StackEntry.isManaAbility()}) until it has finished, the
     * resolution it was nested in becoming the parked one again. One still waiting for a "you may" it made itself
     * stays parked, to be resumed after that is asked. Returns {@code false} when it stopped for another answer or the
     * game ended.
     */
    private boolean finishParkedManaAbility(GameData gameData) {
        while (gameData.pendingEffectResolutionEntry != null
                && gameData.pendingEffectResolutionEntry.isManaAbility()
                && gameData.pendingMayAbilities.size()
                <= gameData.pendingEffectResolutionEntry.getMayAbilitiesWaitingBefore()) {
            StackEntry resumed = gameData.pendingEffectResolutionEntry;
            resumeResolution(gameData, resumed);
            if (gameData.status == GameStatus.FINISHED || gameData.interaction.isAwaitingInput()) {
                return false;
            }
            if (gameData.pendingEffectResolutionEntry == resumed) {
                break;
            }
        }
        return true;
    }

    /**
     * Whether the parked resolution is a mana ability waiting for a "you may" it queued itself (an "unless any player
     * pays" among its steps). That question is at the head of {@code pendingMayAbilities}, so it is asked before the
     * prompt the mana ability was activated under returns: the ability resolves at once (CR 605.3b), and an answer
     * given to the returned prompt would be taken as the queued question's answer.
     */
    private static boolean parkedManaAbilityAwaitsItsOwnMayAbility(GameData gameData) {
        StackEntry parked = gameData.pendingEffectResolutionEntry;
        return parked != null && parked.isManaAbility()
                && gameData.pendingMayAbilities.size() > parked.getMayAbilitiesWaitingBefore();
    }

    /** Resumes Word of Command after the selected card's action and any resulting spell resolve. */
    private boolean resumeWordOfCommandIfReady(GameData gameData) {
        StackEntry pendingEntry = gameData.wordOfCommandPendingResolutionEntry;
        if (pendingEntry == null || gameData.wordOfCommandCastingCard) {
            return false;
        }
        if (gameData.wordOfCommandAwaitingCardResolution
                && gameData.stack.stream().anyMatch(entry -> entry.getCard() != null
                && gameData.wordOfCommandCardId != null
                && gameData.wordOfCommandCardId.equals(entry.getCard().getId()))) {
            return false;
        }

        gameData.wordOfCommandAwaitingCardResolution = false;
        gameData.wordOfCommandPendingResolutionEntry = null;
        gameData.wordOfCommandCardId = null;
        if (gameData.wordOfCommandControllerPlayerId != null && gameData.wordOfCommandControlledPlayerId != null) {
            gameData.endPlayerControl(gameData.wordOfCommandControllerPlayerId,
                    gameData.wordOfCommandControlledPlayerId);
        }
        gameData.wordOfCommandControllerPlayerId = null;
        gameData.wordOfCommandControlledPlayerId = null;
        gameData.pendingEffectResolutionEntry = pendingEntry;
        gameData.pendingEffectResolutionIndex = gameData.wordOfCommandPendingResolutionIndex;
        gameData.wordOfCommandPendingResolutionIndex = 0;
        effectResolutionService.resolveEffectsFrom(gameData, pendingEntry,
                gameData.pendingEffectResolutionIndex);
        return true;
    }

    /**
     * Records the post-answer state observation for a completed input branch.
     *
     * <p>Chained workflows call this at their legacy observation point around opening
     * the next interaction. The non-coalescible decision event remains an ordering
     * barrier on either side. Validation failures and finished games deliberately never
     * reach this epilogue.
     */
    public void publishStateAfterInput(GameData gameData) {
        if (gameData.status != GameStatus.FINISHED) {
            mutationCoordinator.invalidateAllPlayerViews(gameData);
        }
    }

    /**
     * Perform state-based actions, then {@link #processMayAbilitiesThenAutoPass}.
     *
     * <p>Used after penalty-choice and sacrifice handlers that may change game state
     * (life totals, permanents destroyed, etc.) requiring SBA before continuation.
     */
    public void sbaProcessMayAbilitiesThenAutoPass(GameData gameData) {
        gameData.deathReplacementsCanRerunEffect = false;
        gameData.coinFlipChoicesCanRerunEffect = false;
        if (resumeSuspendedInteraction(gameData)) return;
        if (continueDamageAwaitingDeparture(gameData)) return;
        if (loseLifeAsEntersHandler != null && loseLifeAsEntersHandler.resolveAfterDepartureQuestions(gameData)) {
            processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (gameOutcomeService != null) {
            gameOutcomeService.resumeLossReplacement(gameData);
            if (gameData.status == GameStatus.FINISHED) return;
        }
        if (gameData.pendingEffectResolutionEntry == null) {
            stateBasedActionService.performStateBasedActions(gameData);
        }
        if (gameData.status == GameStatus.FINISHED) return;
        processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Continues a damage event that waited for the questions of the departure a replacement performs instead of the
     * damage, or instead of the life loss it causes (CR 616.1f), once they are answered. While a question is still open, and after combat damage (its step
     * checks state-based actions once all of its damage is dealt), no state-based action is checked in the middle of
     * the event: the rest of the epilogue runs without them and this returns {@code true}.
     */
    private boolean continueDamageAwaitingDeparture(GameData gameData) {
        if (damageSupport == null || !awaitsDamageDeparture(gameData)) {
            return false;
        }
        boolean combat = gameData.suspendedReplacementEvent
                instanceof com.github.laxika.magicalvibes.model.replacement.DamageEvent event && event.combat();
        if (!damageSupport.resumeDamageAfterDepartureQuestions(gameData)) {
            return false;
        }
        if (combat || awaitsDamageDeparture(gameData)) {
            processMayAbilitiesThenAutoPass(gameData);
            return true;
        }
        return false;
    }

    /** Whether a damage event is suspended until the questions of a departure it causes are answered. */
    private static boolean awaitsDamageDeparture(GameData gameData) {
        return gameData.suspendedDamageDepartureStep != null
                || gameData.askedLifeLossDeparture != null && gameData.askedLifeLossDeparture.suspended();
    }

    /**
     * Perform state-based actions. If may abilities are pending, process the next
     * one and stop. Otherwise, resume any effect resolution parked for the completed
     * input, then resolve auto-pass and invalidate player views once resolution is idle.
     *
     * <p>Unlike {@link #sbaProcessMayAbilitiesThenAutoPass}, this variant does NOT
     * clear priority passes before auto-pass. Used by multi-permanent and
     * battlefield handlers during mid-resolution processing.
     */
    public void sbaProcessMayAbilitiesThenAutoPassPreservingPriority(GameData gameData) {
        gameData.deathReplacementsCanRerunEffect = false;
        gameData.coinFlipChoicesCanRerunEffect = false;
        if (resumeSuspendedInteraction(gameData)) return;
        if (gameData.pendingEffectResolutionEntry == null) {
            stateBasedActionService.performStateBasedActions(gameData);
        }
        if (gameData.status == GameStatus.FINISHED) return;
        processMayAbilitiesThenAutoPass(gameData, false);
    }

    /**
     * Complete a mana-ability recipient choice without resuming a parked effect resolution.
     *
     * <p>The choice is part of mana-ability activation and retains the legacy priority semantics.
     * A concurrently parked entry belongs to the surrounding may-pay workflow, which resumes it
     * itself. State is still observed only after SBA and auto-pass reach their stable point.
     */
    public void sbaThenAutoPassWithoutResumingParkedResolution(GameData gameData) {
        if (resumeSuspendedInteraction(gameData)) return;
        stateBasedActionService.performStateBasedActions(gameData);
        if (gameData.status == GameStatus.FINISHED) return;
        if (gameData.interaction.isAwaitingInput()) return;
        gameData.priorityPassedBy.clear();
        turnProgressionService.resolveAutoPass(gameData);
        publishStateAfterInput(gameData);
    }
}
