package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.effect.MayEffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.battlefield.DeathReplacementChoicePending;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Answers permanent choices through their contexts' choice continuations ({@link ChoiceContinuationRegistry}), and
 * completes an answer that stopped to ask its death replacements first again once they are chosen (CR 616.1).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermanentChoiceHandlerService {
    private final AbilityActivationService abilityActivationService;
    private final InputCompletionService inputCompletionService;
    private final ChoiceContinuationRegistry choiceContinuationRegistry;
    private final MayEffectHandlerRegistry mayEffectHandlerRegistry;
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

    /**
     * Declines a champion choice, so the champion is sacrificed instead of exiling another creature (CR 702.72a); its
     * death replacements are asked before it leaves (CR 616.1).
     */
    public void handleChampionDeclined(GameData gameData, Player player, boolean accepted) {
        PendingInteraction.PermanentChoice permanentChoice =
                gameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        ChoiceContinuationRegistry.requireDecider(player, permanentChoice);
        if (accepted || !(permanentChoice.context() instanceof PermanentChoiceContext.ChampionCreature)) {
            throw new IllegalStateException("Choose the creature to exile");
        }
        choiceContinuationRegistry.completePermanentDeclined(gameData, player, permanentChoice);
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
     * Completes the multi-permanent choice, choice continuation answer or answered may prompt stopped by
     * {@link #runAskingDeathReplacementsFirst} again with the same answer, once every death
     * replacement it asked about has been chosen; its deaths consume
     * {@link GameData#chosenDeathReplacementsForRerun}.
     */
    public void completeChoiceAgainAfterDeathReplacements(GameData gameData) {
        GameData.DeathReplacementChoiceReplay replay = gameData.pendingDeathReplacementChoiceReplay;
        gameData.pendingDeathReplacementChoiceReplay = null;
        switch (replay) {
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
     * a "you may sacrifice" prompt, through the same continuation as choosing it in {@code context}'s
     * permanent choice. A creature with competing death replacements is then asked about before it
     * leaves (CR 616.1), and the answer is applied again with that choice, exactly as for a chosen one.
     */
    public void completeLoneCandidateAskingDeathReplacementsFirst(GameData gameData, UUID playerId,
                                                                  UUID permanentId,
                                                                  PermanentChoiceContext context) {
        PendingInteraction.PermanentChoice choice = new PendingInteraction.PermanentChoice(
                playerId, java.util.List.of(permanentId), java.util.List.of(), context, "");
        choiceContinuationRegistry.reapply(gameData, new GameData.ContinuationReplay(
                new Player(playerId, gameData.playerIdToName.get(playerId)), choice, permanentId));
    }

    /**
     * Completes {@code permanentId} as {@code player}'s answer to the permanent choice awaited now, through its
     * context's choice continuation.
     */
    public void handlePermanentChosen(GameData gameData, Player player, UUID permanentId) {
        PendingInteraction.PermanentChoice permanentChoice =
                gameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        choiceContinuationRegistry.completePermanent(gameData, player, permanentChoice, permanentId);
    }
}
