package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.effect.MayEffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChosenOpponentSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CelestialJudgmentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.BendOrBreakEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DawnbreakReclaimerEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.MemoriesReturningEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnCardFromGraveyardToHandOfOpponentsChoiceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnAurasFromGraveyardAttachedToCreaturesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ToymakersTrapEffectHandler;
import com.github.laxika.magicalvibes.service.battlefield.DeathReplacementChoicePending;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.Set;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Dispatcher for permanent choice inputs. Validates the incoming choice
 * and delegates to the appropriate thematic handler service.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermanentChoiceHandlerService {
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.trigger.StackedModalTriggerService stackedModalTriggerService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.battlefield.GraveyardTargetingService graveyardTargetingService;
    private final com.github.laxika.magicalvibes.service.PermanentAuctionService permanentAuctionService;

    private final LibraryChoiceHandlerService libraryChoiceHandlerService;

    private final PermanentChoiceTriggerHandlerService triggerHandler;
    private final PermanentChoiceSpellHandlerService spellHandler;
    private final PermanentChoiceBattlefieldHandlerService battlefieldHandler;
    private final AbilityActivationService abilityActivationService;
    private final BendOrBreakEffectHandler bendOrBreakEffectHandler;
    private final DawnbreakReclaimerEffectHandler dawnbreakReclaimerEffectHandler;
    private final MemoriesReturningEffectHandler memoriesReturningEffectHandler;
    private final ChosenOpponentSupport chosenOpponentSupport;
    private final InputCompletionService inputCompletionService;
    private final ChoiceContinuationRegistry choiceContinuationRegistry;
    private final ReturnCardFromGraveyardToHandOfOpponentsChoiceEffectHandler
            returnCardFromGraveyardToHandOfOpponentsChoiceEffectHandler;
    private final ReturnAurasFromGraveyardAttachedToCreaturesEffectHandler
            returnAurasFromGraveyardAttachedToCreaturesEffectHandler;
    private final MayEffectHandlerRegistry mayEffectHandlerRegistry;
    private final ToymakersTrapEffectHandler toymakersTrapEffectHandler;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.InventoryManagementEffectHandler
            inventoryManagementEffectHandler;
    private final CelestialJudgmentEffectHandler celestialJudgmentEffectHandler;
    private final org.springframework.beans.factory.ObjectProvider<MultiPermanentChoiceHandlerService>
            multiPermanentChoiceHandlerServiceProvider;
    private final org.springframework.beans.factory.ObjectProvider<
            com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline> abilityActivationPipelineProvider;
    private final org.springframework.beans.factory.ObjectProvider<MayAbilityHandlerService>
            mayAbilityHandlerServiceProvider;
    private final org.springframework.beans.factory.ObjectProvider<
            com.github.laxika.magicalvibes.service.spell.SpellCastingService> spellCastingServiceProvider;
    private final org.springframework.beans.factory.ObjectProvider<com.github.laxika.magicalvibes.service.GameService>
            gameServiceProvider;
    private final org.springframework.beans.factory.ObjectProvider<
            com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService> combatAttackServiceProvider;
    private final org.springframework.beans.factory.ObjectProvider<
            com.github.laxika.magicalvibes.service.combat.block.CombatBlockService> combatBlockServiceProvider;

    @Autowired
    @Lazy
    private InteractionHandlerRegistry interactionHandlerRegistry;

    /** Declines a champion choice, so the permanent is sacrificed instead of exiling another one (CR 702.72a). */
    public void handleChampionDeclined(GameData gameData, Player player, boolean accepted) {
        PendingInteraction.PermanentChoice permanentChoice =
                gameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        if (permanentChoice == null || !player.getId().equals(permanentChoice.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }
        if (accepted || !(permanentChoice.context() instanceof PermanentChoiceContext.ChampionCreature champion)) {
            throw new IllegalStateException("Choose the creature to exile");
        }
        gameData.interaction.clearAwaitingInput();
        gameData.interaction.clearPermanentChoiceContext();
        // Declining sacrifices the champion; its death replacements are asked before it leaves.
        if (!completeAskingDeathReplacementsFirst(gameData, permanentChoice, null)) {
            throw new IllegalStateException("A declined champion choice is a sacrifice: " + champion);
        }
    }

    /**
     * Completes {@code permanentId} as the answer to {@code choice} when its completion changes
     * nothing before it sacrifices or destroys the chosen permanent (or the batch of permanents
     * chosen so far, for the "each player chooses ... then destroy" contexts). A creature it would kill that has
     * competing death replacements, one of them keeping the card, is then asked about first
     * (CR 616.1): the completion stops, its controller chooses, and
     * {@link #completeChoiceAgainAfterDeathReplacements} completes the same answer again with that
     * choice. Returns {@code false}, doing nothing, for any other choice.
     */
    private boolean completeAskingDeathReplacementsFirst(GameData gameData,
                                                         PendingInteraction.PermanentChoice choice,
                                                         UUID permanentId) {
        if (!killsBeforeChangingAnything(choice, permanentId)) {
            return false;
        }
        runAskingDeathReplacementsFirst(gameData,
                () -> completeKillingChoice(gameData, choice, permanentId),
                new GameData.PermanentChoiceReplay(choice, permanentId));
        return true;
    }

    /**
     * Runs {@code decline}, the completion of {@code player} declining {@code ability}, a "you may
     * sacrifice" prompt whose decline changes nothing before it sacrifices the picks collected from
     * the players before (Innocent Traveler, Brain Gorgers). A creature it would kill that has
     * competing death replacements is then asked about before it leaves (CR 616.1), and the decline
     * is completed again through {@code ability}'s may handler once its controller has chosen.
     * {@code decline} must close the window (an {@link InputCompletionService} epilogue does) before
     * anything that isn't part of that sacrifice.
     */
    public void declineAskingDeathReplacementsFirst(GameData gameData, Player player, PendingMayAbility ability,
                                                    Runnable decline) {
        answerAskingDeathReplacementsFirst(gameData, player, ability, false, decline);
    }

    /**
     * Runs {@code answer}, the completion of {@code player} answering {@code ability} with
     * {@code accepted}, a "you may" prompt whose answer changes nothing before it sacrifices or
     * destroys (Rishadan Cutpurse's unpaid "or sacrifice", Fandaniel's accepted sacrifice, ...). A
     * creature it would kill that has competing death replacements is then asked about before it
     * leaves (CR 616.1), and the same answer is completed again through {@code ability}'s may handler
     * once its controller has chosen. {@code answer} must close the window (an
     * {@link InputCompletionService} epilogue does) before anything that isn't part of that removal.
     *
     * @return {@code true} when the answer stopped to ask
     */
    public boolean answerAskingDeathReplacementsFirst(GameData gameData, Player player, PendingMayAbility ability,
                                                      boolean accepted, Runnable answer) {
        return runAskingDeathReplacementsFirst(gameData, answer,
                new GameData.MayAnswerReplay(player, ability, accepted));
    }

    /**
     * Runs {@code completion}, the completion of an answered choice that changes nothing before it
     * kills, with the death replacement window open. A creature it would kill that has competing
     * death replacements is then asked about before it leaves (CR 616.1): the completion stops,
     * {@code replay} is stored, and {@link #completeChoiceAgainAfterDeathReplacements} completes the
     * same answer again once every replacement is chosen. The window is closed when this returns.
     *
     * @return {@code true} when the completion stopped to ask
     */
    public boolean runAskingDeathReplacementsFirst(GameData gameData, Runnable completion,
                                                GameData.DeathReplacementChoiceReplay replay) {
        boolean rerunCurrentEffect = gameData.rerunCurrentEffectAfterInteraction;
        gameData.deathReplacementsCanRerunEffect = true;
        boolean stopped = false;
        try {
            completion.run();
        } catch (DeathReplacementChoicePending pending) {
            stopped = true;
            // The stack object's parked resolution stays as it is; only this completion is redone.
            gameData.rerunCurrentEffectAfterInteraction = rerunCurrentEffect;
            gameData.pendingDeathReplacementChoiceReplay = replay;
            inputCompletionService.publishStateAfterInput(gameData);
        } finally {
            gameData.deathReplacementsCanRerunEffect = false;
            if (!stopped) {
                gameData.chosenDeathReplacementsForRerun.clear();
                DepartureService.discardAnsweredRerunBatch(gameData);
            }
        }
        return stopped;
    }

    /**
     * Completes the permanent choice, multi-permanent choice, choice continuation answer or answered may prompt stopped by
     * {@link #runAskingDeathReplacementsFirst} again with the same answer, once every death
     * replacement it asked about has been chosen; its deaths consume
     * {@link GameData#chosenDeathReplacementsForRerun}.
     */
    public void completeChoiceAgainAfterDeathReplacements(GameData gameData) {
        GameData.DeathReplacementChoiceReplay replay = gameData.pendingDeathReplacementChoiceReplay;
        gameData.pendingDeathReplacementChoiceReplay = null;
        switch (replay) {
            case GameData.PermanentChoiceReplay choiceReplay ->
                    completeAskingDeathReplacementsFirst(gameData, choiceReplay.choice(), choiceReplay.permanentId());
            case GameData.MultiPermanentChoiceReplay multiReplay ->
                    multiPermanentChoiceHandlerServiceProvider.getObject()
                            .completeAskingDeathReplacementsFirst(
                                    gameData, multiReplay.choice(), multiReplay.permanentIds());
            case GameData.MayAnswerReplay answerReplay
                    when mayEffectHandlerRegistry.getHandler(answerReplay.ability().effects().getFirst()) == null ->
                    mayAbilityHandlerServiceProvider.getObject().completeResolutionTimeMayChoiceAgain(
                            gameData, answerReplay.player(), answerReplay.accepted(), answerReplay.ability());
            case GameData.MayAnswerReplay answerReplay ->
                    mayEffectHandlerRegistry.getHandler(answerReplay.ability().effects().getFirst())
                            .handle(gameData, answerReplay.player(), answerReplay.accepted(), answerReplay.ability());
            case GameData.InteractionAnswerReplay answerReplay -> {
                gameData.interaction.beginInteraction(answerReplay.interaction());
                interactionHandlerRegistry.dispatchAnswer(gameData, answerReplay.player(),
                        (InteractionAnswer) answerReplay.answer());
            }
            case GameData.ActivationReplay activationReplay -> payAgainAfterDeathReplacements(gameData,
                    () -> inResumedPromptWindow(gameData, () -> abilityActivationPipelineProvider.getObject()
                            .activate(gameData, activationReplay.player(), activationReplay.request())));
            case GameData.SpellCastReplay castReplay -> payAgainAfterDeathReplacements(gameData,
                    () -> spellCastingServiceProvider.getObject()
                            .completeCastAfterCostSacrificeAnswers(gameData, castReplay));
            case GameData.TurnFaceUpReplay turnFaceUpReplay -> payAgainAfterDeathReplacements(gameData,
                    () -> gameServiceProvider.getObject()
                            .completeTurnFaceUpAfterCostSacrificeAnswers(gameData, turnFaceUpReplay));
            case GameData.PlotReplay plotReplay -> payAgainAfterDeathReplacements(gameData,
                    () -> spellCastingServiceProvider.getObject().plotAfterLifeCostAnswers(gameData, plotReplay));
            case GameData.MayPaymentReplay mayReplay -> payAgainAfterDeathReplacements(gameData,
                    () -> mayEffectHandlerRegistry.getHandler(mayReplay.ability().effects().getFirst())
                            .handle(gameData, mayReplay.player(), true, mayReplay.ability()));
            case GameData.ManaAbilityLifeCostReplay manaReplay -> payAgainAfterDeathReplacements(gameData,
                    () -> abilityActivationService.activateManaAbilityAgainAfterLifeCostAnswers(gameData, manaReplay));
            case GameData.AttackDeclarationReplay attackReplay -> payAgainAfterDeathReplacements(gameData,
                    () -> combatAttackServiceProvider.getObject()
                            .completeAttackAfterLifeCostAnswers(gameData, attackReplay));
            case GameData.BlockDeclarationReplay blockReplay -> payAgainAfterDeathReplacements(gameData,
                    () -> combatBlockServiceProvider.getObject()
                            .completeBlocksAfterLifeCostAnswers(gameData, blockReplay));
            case GameData.ContinuationReplay continuationReplay ->
                    choiceContinuationRegistry.reapply(gameData, continuationReplay);
        }
    }

    /**
     * Runs {@code activation}, an activation made again once its death replacements are chosen. A mana ability
     * activated during a payment prompt asked in front of that prompt (CR 605.3a), so the prompt is active again while
     * it is made, as it was when it was first made.
     */
    private void inResumedPromptWindow(GameData gameData, Runnable activation) {
        boolean nested = gameData.interaction.activeInteraction() == null
                && interactionHandlerRegistry.resumeSuspended(gameData);
        if (nested) {
            gameData.interaction.openNestedPromptWindow();
        }
        try {
            activation.run();
        } finally {
            if (nested) {
                gameData.interaction.closeNestedPromptWindow();
            }
        }
    }

    /**
     * Pays a cost again that stopped before its sacrifices to ask their death replacements (CR 616.1), with the
     * answers taken from the answered batch; whatever the payment didn't consume is dropped afterwards.
     */
    private static void payAgainAfterDeathReplacements(GameData gameData, Runnable payment) {
        java.util.Set<UUID> answered = DepartureService.takeAnswersForPayment(gameData);
        try {
            payment.run();
        } finally {
            answered.forEach(gameData.chosenDeathReplacementsForRerun::remove);
        }
    }

    /**
     * Sacrifices {@code permanentId}, the only candidate {@code playerId} has after answering "yes" to
     * a "you may sacrifice" prompt, through the same completion as choosing it in {@code context}'s
     * permanent choice. A creature with competing death replacements is then asked about before it
     * leaves (CR 616.1), and the completion is redone with that answer, exactly as for a chosen one.
     */
    public void completeLoneCandidateAskingDeathReplacementsFirst(GameData gameData, UUID playerId,
                                                                  UUID permanentId,
                                                                  PermanentChoiceContext context) {
        PendingInteraction.PermanentChoice choice = new PendingInteraction.PermanentChoice(
                playerId, java.util.List.of(permanentId), java.util.List.of(), context, "");
        if (!completeAskingDeathReplacementsFirst(gameData, choice, permanentId)) {
            throw new IllegalStateException("Not a sacrifice or destroy choice: " + context);
        }
    }

    /**
     * Whether answering {@code choice} with {@code permanentId} ({@code null} for a declined champion choice)
     * changes nothing before it sacrifices, destroys or otherwise kills, so the completion can be stopped for a
     * CR 616.1 question and completed again.
     */
    private static boolean killsBeforeChangingAnything(PendingInteraction.PermanentChoice choice, UUID permanentId) {
        PermanentChoiceContext context = choice.context();
        return context instanceof PermanentChoiceContext.SacrificeCreature
                || context instanceof PermanentChoiceContext.LegendRule
                || context instanceof PermanentChoiceContext.ChampionCreature && permanentId == null
                || context instanceof PermanentChoiceContext.SacrificePermanentToEnter toEnter
                        && !toEnter.controllerId().equals(permanentId)
                || context instanceof PermanentChoiceContext.LandCasualty casualty
                        && !casualty.controllerId().equals(permanentId)
                || context instanceof PermanentChoiceContext.DestroyChosenCreature destroy
                        && !destroy.exile()
                || context instanceof PermanentChoiceContext.ExploitSacrifice
                || context instanceof PermanentChoiceContext.SacrificePermanentThen
                || context instanceof PermanentChoiceContext.MaySacrificeForCounterOnSource
                || context instanceof PermanentChoiceContext.TormentSacrifice
                || context instanceof PermanentChoiceContext.LandEquilibriumSacrifice
                || context instanceof PermanentChoiceContext.CelestialJudgmentChoice;
    }

    private void completeKillingChoice(GameData gameData, PendingInteraction.PermanentChoice choice,
                                       UUID permanentId) {
        switch (choice.context()) {
            case PermanentChoiceContext.SacrificeCreature sacrificeCreature ->
                    battlefieldHandler.handleSacrificeCreature(gameData, permanentId, sacrificeCreature);
            case PermanentChoiceContext.LegendRule legendRule ->
                    battlefieldHandler.handleLegendRule(gameData, choice.playerId(), permanentId, legendRule);
            case PermanentChoiceContext.ChampionCreature champion ->
                    battlefieldHandler.handleChampionDeclined(gameData, champion);
            case PermanentChoiceContext.SacrificePermanentToEnter toEnter ->
                    battlefieldHandler.handleSacrificePermanentToEnter(gameData, permanentId, toEnter);
            case PermanentChoiceContext.LandCasualty casualty ->
                    battlefieldHandler.handleLandCasualty(gameData, permanentId, casualty);
            case PermanentChoiceContext.LandEquilibriumSacrifice landEquilibrium ->
                    battlefieldHandler.handleLandEquilibriumSacrifice(gameData, permanentId, landEquilibrium);
            case PermanentChoiceContext.DestroyChosenCreature destroyChosenCreature ->
                    battlefieldHandler.handleDestroyChosenCreature(gameData, permanentId, destroyChosenCreature);
            case PermanentChoiceContext.ExploitSacrifice exploitSac ->
                    battlefieldHandler.handleExploitSacrifice(gameData, permanentId, exploitSac);
            case PermanentChoiceContext.SacrificePermanentThen spt ->
                    battlefieldHandler.handleSacrificePermanentThen(gameData, permanentId, spt);
            case PermanentChoiceContext.MaySacrificeForCounterOnSource msfc ->
                    battlefieldHandler.handleMaySacrificeForCounterOnSource(gameData, permanentId, msfc);
            case PermanentChoiceContext.TormentSacrifice tormentSacrifice ->
                    battlefieldHandler.handleTormentSacrifice(gameData, permanentId, tormentSacrifice);
            case PermanentChoiceContext.CelestialJudgmentChoice celestialJudgmentChoice -> {
                celestialJudgmentEffectHandler.completeChoice(gameData, permanentId, celestialJudgmentChoice);
                if (!gameData.interaction.isAwaitingInput()) {
                    inputCompletionService.sbaProcessMayAbilitiesThenAutoPassPreservingPriority(gameData);
                }
            }
            default -> throw new IllegalStateException("Not a sacrifice or destroy choice: " + choice.context());
        }
    }

    public void handlePermanentChosen(GameData gameData, Player player, UUID permanentId) {
        PendingInteraction.PermanentChoice permanentChoice =
                gameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        if (permanentChoice != null && choiceContinuationRegistry.handles(permanentChoice.context())) {
            choiceContinuationRegistry.completePermanent(gameData, player, permanentChoice, permanentId);
            return;
        }
        ChoiceContinuationRegistry.requireDecider(player, permanentChoice);

        UUID playerId = player.getId();
        Set<UUID> validIds = permanentChoice.validIds();

        // Validate before touching interaction state: a rejected answer must leave the prompt
        // standing so the player can answer again. Clearing first and then throwing destroys the
        // only thing that would resume the entry parked in pendingEffectResolutionEntry, wedging
        // the game (and with it deferPlayerLossCheck) on nothing worse than a stale client answer.
        if (!validIds.contains(permanentId)) {
            throw new IllegalStateException(
                    triggerHandler.rejectedChoiceMessage(gameData, permanentChoice.context(), permanentId));
        }

        gameData.interaction.clearAwaitingInput();
        gameData.interaction.clearPermanentChoiceContext();

        if (completeAskingDeathReplacementsFirst(gameData, permanentChoice, permanentId)) {
            return;
        }

        PermanentChoiceContext context = permanentChoice.context();

        if (context instanceof PermanentChoiceContext.LibraryNinjutsu libraryNinjutsu) {
            libraryChoiceHandlerService.completeLibraryNinjutsuChoice(gameData, player, permanentId, libraryNinjutsu);
        } else if (context instanceof PermanentChoiceContext.AuraEntryBatchChoice auraEntry) {
            battlefieldHandler.handleAuraEntryBatchChoice(gameData, permanentId, auraEntry);
        } else if (context instanceof PermanentChoiceContext.InventoryManagementAttachment attachmentChoice) {
            inventoryManagementEffectHandler.completeCreatureChoice(gameData, permanentId, attachmentChoice);
        } else if (context instanceof PermanentChoiceContext.PermanentAuctionAuraHost auctionHost) {
            permanentAuctionService.completeAuraHostChoice(gameData, permanentId, auctionHost);
        } else if (context instanceof PermanentChoiceContext.AttachReturnedAuraToCreature attachAura) {
            returnAurasFromGraveyardAttachedToCreaturesEffectHandler.completeCreatureChoice(
                    gameData, permanentId, attachAura);
        } else if (context instanceof PermanentChoiceContext.LegendRule legendRule) {
            battlefieldHandler.handleLegendRule(gameData, playerId, permanentId, legendRule);
        } else if (context instanceof PermanentChoiceContext.LandEquilibriumSacrifice landEquilibrium) {
            battlefieldHandler.handleLandEquilibriumSacrifice(gameData, permanentId, landEquilibrium);
        } else if (context instanceof PermanentChoiceContext.TormentSacrifice tormentSacrifice) {
            battlefieldHandler.handleTormentSacrifice(gameData, permanentId, tormentSacrifice);
        } else if (context instanceof PermanentChoiceContext.DestroyChosenCreature destroyChosenCreature) {
            battlefieldHandler.handleDestroyChosenCreature(gameData, permanentId, destroyChosenCreature);
        } else if (context instanceof PermanentChoiceContext.ChooseOpponentGainsControlOfSource chooseOpponent) {
            battlefieldHandler.handleChooseOpponentGainsControlOfSource(gameData, permanentId, chooseOpponent);
        } else if (context instanceof PermanentChoiceContext.ToymakersTrapOpponentChoice chooseOpponent) {
            toymakersTrapEffectHandler.completeOpponentChoice(gameData, permanentId, chooseOpponent);
            if (!gameData.interaction.isAwaitingInput()) {
                inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
            }
        } else if (context instanceof PermanentChoiceContext.ChooseOpponentForTargetingRelay chooseOpponent) {
            battlefieldHandler.handleChooseOpponentForTargetingRelay(gameData, permanentId, chooseOpponent);
        } else if (context instanceof PermanentChoiceContext.ChooseOpponentThenSearchLandDifference chooseOpponent) {
            battlefieldHandler.handleChooseOpponentThenSearchLandDifference(gameData, permanentId, chooseOpponent);
        } else if (context instanceof PermanentChoiceContext.ChooseOpponentGainsControlOfSourceAndMatchingPermanents chooseOpponent) {
            battlefieldHandler.handleTapAndChooseOpponentGainsControl(gameData, permanentId, chooseOpponent);
        } else if (context instanceof PermanentChoiceContext.ChooseOpponentForSelfFlicker chooseOpponent) {
            battlefieldHandler.handleChooseOpponentForSelfFlicker(gameData, permanentId, chooseOpponent);
        } else if (context instanceof PermanentChoiceContext.ChooseOpponentForSubtype chooseOpponent) {
            battlefieldHandler.handleChooseOpponentForSubtype(gameData, permanentId, chooseOpponent);
        } else if (context instanceof PermanentChoiceContext.ChooseOpponentThen chooseOpponent) {
            chosenOpponentSupport.complete(gameData, permanentId, chooseOpponent);
        } else if (context instanceof PermanentChoiceContext.MemoriesReturningOpponentChoice memoriesChoice) {
            memoriesReturningEffectHandler.completeOpponentChoice(gameData, permanentId, memoriesChoice);
        } else if (context instanceof PermanentChoiceContext.MausoleumTurnkeyOpponentChoice mausoleumTurnkeyChoice) {
            returnCardFromGraveyardToHandOfOpponentsChoiceEffectHandler.completeOpponentChoice(
                    gameData, permanentId, mausoleumTurnkeyChoice);
        } else if (context instanceof PermanentChoiceContext.ActivatedAbilityCostChoice) {
            if (permanentId.equals(playerId)) {
                abilityActivationPipelineProvider.getObject().closeCost(gameData, player);
            } else {
                abilityActivationPipelineProvider.getObject().answerPermanentCost(gameData, player, permanentId);
            }
        } else if (context instanceof PermanentChoiceContext.ActivatedAbilityOpponentTarget opponentTarget) {
            abilityActivationService.handleOpponentChosenTarget(gameData, player, permanentId, opponentTarget);
        } else if (context instanceof PermanentChoiceContext.ActivatedAbilitySoleOpponentTarget opponentTarget) {
            abilityActivationService.handleSoleOpponentChosenTarget(gameData, player, permanentId, opponentTarget);
        } else if (context instanceof PermanentChoiceContext.RecordChosenPermanents chosen) {
            battlefieldHandler.handleRecordChosenPermanents(gameData, permanentId, chosen);
        } else if (context instanceof PermanentChoiceContext.SacrificePermanentToEnter sacToEnter) {
            battlefieldHandler.handleSacrificePermanentToEnter(gameData, permanentId, sacToEnter);
        } else if (context instanceof PermanentChoiceContext.LandCasualty landCasualty) {
            battlefieldHandler.handleLandCasualty(gameData, permanentId, landCasualty);
        } else if (context instanceof PermanentChoiceContext.SpellRetarget retarget) {
            spellHandler.handleSpellRetarget(gameData, permanentId, retarget);
        } else if (context instanceof PermanentChoiceContext.PsychicBattleRetarget retarget) {
            spellHandler.handlePsychicBattleRetarget(gameData, permanentId, retarget);
        } else if (context instanceof PermanentChoiceContext.ChooseOpponentToChooseTriggerTarget chooser) {
            triggerHandler.handleChooseOpponentToChooseTriggerTarget(gameData, permanentId, chooser);
        } else if (context instanceof PermanentChoiceContext.CopyPermanentTargetedBySpell) {
            triggerHandler.handleCopyPermanentTargetedBySpell(gameData, permanentId);
        } else if (context instanceof PermanentChoiceContext.RandomOpponentDamageChoice randomDamage) {
            triggerHandler.handleRandomOpponentDamageChoice(gameData, permanentId, randomDamage);
        } else if (context instanceof PermanentChoiceContext.ResolvingModalTarget rmt) {
            triggerHandler.handleResolvingModalTarget(gameData, permanentId, rmt);
        } else if (context instanceof PermanentChoiceContext.CastCostChoice castCost) {
            spellCastingServiceProvider.getObject().completeCastCostChoice(gameData, castCost.cast(),
                    castCost.key(), permanentId, null);
        } else if (context instanceof PermanentChoiceContext.CastStepTargets cst) {
            spellHandler.handleCastStepTarget(gameData, permanentId, cst);
        } else if (context instanceof PermanentChoiceContext.FreeCastTargets freeCastTargets) {
            spellHandler.handleFreeCastTarget(gameData, permanentId, freeCastTargets);
        } else if (context instanceof PermanentChoiceContext.OpponentChosenSpellTarget opponentTarget) {
            spellHandler.handleOpponentChosenSpellTarget(gameData, permanentId, opponentTarget);
        } else if (context instanceof PermanentChoiceContext.OpponentChosenSpellTargets opponentTargets) {
            spellHandler.handleOpponentChosenSpellTargets(gameData, permanentId, opponentTargets);
        } else if (context instanceof PermanentChoiceContext.TargetPlayerGraveyardCardsTrigger playerTarget) {
            graveyardTargetingService.chooseTargetPlayersGraveyardCards(gameData, permanentId, playerTarget);
        } else if (context instanceof PermanentChoiceContext.AttackTriggerTarget att) {
            triggerHandler.handleAttackTrigger(gameData, permanentId, att);
        } else if (context instanceof PermanentChoiceContext.TokenAttackTargetChoice tokenAttack) {
            triggerHandler.handleTokenAttackTargetChoice(gameData, permanentId, tokenAttack);
        } else if (context instanceof PermanentChoiceContext.EntersTriggerTarget ett) {
            triggerHandler.handleEntersTrigger(gameData, permanentId, ett);
        } else if (context instanceof PermanentChoiceContext.StackedModalTriggerTarget stackedModalTarget) {
            stackedModalTriggerService.handleTargetChosen(gameData, permanentId, stackedModalTarget);
        } else if (context instanceof PermanentChoiceContext.ModeChoosingOpponent modeChoosingOpponent) {
            stackedModalTriggerService.handleModeChooserChosen(gameData, permanentId, modeChoosingOpponent);
        } else if (context instanceof PermanentChoiceContext.DayNightTransformAttachment dnta) {
            triggerHandler.handleDayNightTransformAttachment(gameData, permanentId, dnta);
        } else if (context instanceof PermanentChoiceContext.PucasMischiefOwnTarget pmot) {
            triggerHandler.handlePucasMischiefOwnTarget(gameData, permanentId, pmot);
        } else if (context instanceof PermanentChoiceContext.PucasMischiefOpponentTarget pmot) {
            triggerHandler.handlePucasMischiefOpponentTarget(gameData, permanentId, pmot);
        } else if (context instanceof PermanentChoiceContext.ETBSpellTargetTrigger etbStt) {
            triggerHandler.handleETBSpellTargetTrigger(gameData, permanentId, etbStt);
        } else if (context instanceof PermanentChoiceContext.ETBTokenMultiTargetTrigger etbMtt) {
            triggerHandler.handleETBTokenMultiTargetTrigger(gameData, permanentId, etbMtt);
        } else if (context instanceof PermanentChoiceContext.SagaChapterTarget sct) {
            triggerHandler.handleSagaChapterTarget(gameData, permanentId, sct);
        } else if (context instanceof PermanentChoiceContext.SagaChapterPlayerTarget scpt) {
            triggerHandler.handleSagaChapterPlayerTarget(gameData, permanentId, scpt);
        } else if (context instanceof PermanentChoiceContext.JuxtaposeTieBreak juxtaposeTieBreak) {
            battlefieldHandler.handleJuxtaposeTieBreak(gameData, permanentId, juxtaposeTieBreak);
        } else if (context instanceof PermanentChoiceContext.ChooseCreatureAsEnter ccae) {
            battlefieldHandler.handleChooseCreatureAsEnter(gameData, permanentId, ccae);
        } else if (context instanceof PermanentChoiceContext.ChoosePermanentAsEnter cpeae) {
            battlefieldHandler.handleChoosePermanentAsEnter(gameData, permanentId, cpeae);
        } else if (context instanceof PermanentChoiceContext.ChoosePlayerAsEnter cpae) {
            battlefieldHandler.handleChoosePlayerAsEnter(gameData, permanentId, cpae);
        } else if (context instanceof PermanentChoiceContext.ChooseNonlandPermanentAsEnter ncpae) {
            battlefieldHandler.handleChooseNonlandPermanentAsEnter(gameData, permanentId, ncpae);
        } else if (context instanceof PermanentChoiceContext.ChooseEquipmentToAttachAsEnter equipmentChoice) {
            battlefieldHandler.handleChooseEquipmentToAttachAsEnter(gameData, permanentId, equipmentChoice);
        } else if (context instanceof PermanentChoiceContext.ResolutionCostPayment payment) {
            battlefieldHandler.handleResolutionCostPayment(gameData, permanentId, payment);
        } else if (context instanceof PermanentChoiceContext.ManaAbilityAddToChosenPlayer manaChosen) {
            battlefieldHandler.handleManaAbilityAddToChosenPlayer(gameData, permanentId, manaChosen);
        } else if (context instanceof PermanentChoiceContext.BendOrBreakOpponentChoice) {
            bendOrBreakEffectHandler.completeOpponentChoice(gameData, permanentId);
        } else if (context instanceof PermanentChoiceContext.DawnbreakReclaimerOpponentChoice) {
            dawnbreakReclaimerEffectHandler.completeOpponentChoice(gameData, permanentId);
        } else if (context instanceof PermanentChoiceContext.CuratorOpponentChoice) {
            battlefieldHandler.handleCuratorOpponentChoice(gameData, permanentId);
        } else if (gameData.interaction.pendingAuraCard() != null) {
            battlefieldHandler.handlePendingAuraPlacement(gameData, playerId, permanentId);
        } else {
            throw new IllegalStateException("No pending permanent choice context");
        }
    }

}
