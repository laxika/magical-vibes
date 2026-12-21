package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.VoteChoiceContext;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.JinnieFayTokenReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseColorForSourceEffect;
import com.github.laxika.magicalvibes.model.effect.SubtypeChoiceOnEnterEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.EachPlayerChoosesPlanarModeEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ToymakersTrapEffectHandler;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import com.github.laxika.magicalvibes.service.input.choice.ReplacementEffectOrderContinuation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChoiceHandlerService {

    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService
            triggeredAbilityStackService;
    @Autowired @Lazy
    private PermanentChoiceHandlerService permanentChoiceHandlerService;
    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.trigger.StackedDividedDamageTriggerService stackedDividedDamageTriggerService;

    private final org.springframework.beans.factory.ObjectProvider<com.github.laxika.magicalvibes.service.effect.normalfx.VentureIntoDungeonEffectHandler> ventureHandlerProvider;
    private final org.springframework.beans.factory.ObjectProvider<com.github.laxika.magicalvibes.service.spell.CastSessionService> castSessionServiceProvider;

    private final GameQueryService gameQueryService;
    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService permanentRemovalService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final InputCompletionService inputCompletionService;
    private final ChoiceContinuationRegistry choiceContinuationRegistry;
    private final TurnProgressionService turnProgressionService;
    private final com.github.laxika.magicalvibes.service.state.StateBasedActionService stateBasedActionService;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.VotingSupport votingSupport;
    private final org.springframework.beans.factory.ObjectProvider<MultiPermanentChoiceHandlerService>
            multiPermanentChoiceHandlerServiceProvider;
    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport lifeSupport;
    private final ToymakersTrapEffectHandler toymakersTrapEffectHandler;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.RedistributePlayerLifeTotalsSupport redistributePlayerLifeTotalsSupport;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.UnlockControlledRoomDoorEffectHandler
            unlockControlledRoomDoorEffectHandler;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.PrisonersDilemmaEffectHandler
            prisonersDilemmaEffectHandler;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.ZndrsplatsJudgmentEffectHandler
            zndrsplatsJudgmentEffectHandler;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.ChooseOptionEffectHandler
            chooseOptionEffectHandler;
    private final EachPlayerChoosesPlanarModeEffectHandler eachPlayerChoosesPlanarModeEffectHandler;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.VoteEffectHandler voteEffectHandler;

    @Autowired @Lazy
    private LibraryChoiceHandlerService libraryChoiceHandlerService;

    @Autowired @Lazy
    private AbilityActivationService abilityActivationService;

    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.spell.SpellCastingService spellCastingService;

    @Autowired @Lazy
    private ReplacementOrderService replacementOrderService;

    @Autowired @Lazy
    private ReplacementEffectOrderContinuation replacementEffectOrderContinuation;

    /**
     * Whether {@code context} asks the player to choose (name) a card name, so a static "the name
     * ... can't be chosen" ability (Glimpse, the Unthinkable) restricts the answer and its offered
     * suggestions. Liar's Pendulum's later yes/no guess shares the context but is not a name choice.
     */
    public static boolean isCardNameChoice(ChoiceContext context) {
        return context != null && context.acceptsUnlistedKey();
    }

    public void handleListChoice(GameData gameData, Player player, String colorName) {
        if (gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class) == null) {
            throw new IllegalStateException("Not awaiting color choice");
        }
        PendingInteraction.ColorChoice colorChoice =
                gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        if (choiceContinuationRegistry.handles(colorChoice.context())) {
            choiceContinuationRegistry.completeList(gameData, player, colorChoice, colorName);
            return;
        }
        ChoiceContinuationRegistry.requireDecider(player, colorChoice);
        // An answer names one of the offered keys; only a card name may be typed instead of picked (CR 201.4).
        ChoiceContinuationRegistry.requireListedKey(colorChoice, colorName);
        if (colorChoice.context() instanceof ChoiceContext.CastCounterTypeChoice choice) {
            if (!colorChoice.keys().contains(colorName)) throw new IllegalArgumentException("Invalid counter type");
            gameData.interaction.clearAwaitingInput();
            spellCastingService.completeCastCounterTypeChoice(gameData, choice, colorName);
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.ActivatedAbilityForageCostChoice) {
            if (!colorChoice.keys().contains(colorName)) {
                throw new IllegalArgumentException("Invalid forage payment choice");
            }
            abilityActivationService.handleForageCostChosen(gameData, player, "Sacrifice a Food".equals(colorName));
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.HeldCardsZoneChoice choice) {
            libraryChoiceHandlerService.completeHeldCardsZoneChoice(gameData, player, choice, colorName);
            return;
        }

        if (colorChoice.context() instanceof ChoiceContext.AdditionalVoteChoice offer) {
            handleAdditionalVoteChoice(gameData, player, colorName, offer);
            return;
        }
        if (colorChoice.context() instanceof VoteChoiceContext
                && colorChoice.keys().contains(colorName)
                && votingSupport.offerAdditionalVote(gameData, player.getId(), colorChoice, colorName, List.of())) {
            return;
        }

        if (colorChoice.context() instanceof ChoiceContext.VentureChoice choice) {
            ventureHandlerProvider.getObject().completeChoice(gameData, choice, colorName);
            inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (colorChoice.context() instanceof ChoiceContext.UnlockRoomDoorChoice ctx) {
            unlockControlledRoomDoorEffectHandler.completeChoice(gameData, colorName, ctx);
            return;
        }

        if (colorChoice.context() instanceof ChoiceContext.CastStepChoice ctx) {
            castSessionServiceProvider.getObject().answerChoice(gameData, player, colorName, ctx);
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.CastAlternativeCostChoice ctx) {
            spellCastingService.completeCastAlternativeCostChoice(gameData, player, colorName, ctx);
            return;
        }

        if (colorChoice.context() instanceof ChoiceContext.SagaChapterCounterAssignment ctx) {
            handleSagaChapterCounterAssignment(gameData, player, colorName, colorChoice, ctx);
            return;
        }

        if (colorChoice.context() instanceof ChoiceContext.CounterDistributionAssignment ctx) {
            handleCounterDistributionAssignment(gameData, player, colorName, colorChoice, ctx);
            return;
        }

        if (colorChoice.context() instanceof ChoiceContext.ToymakersTrapChoice ctx) {
            if (!colorChoice.keys().contains(colorName)) {
                throw new IllegalArgumentException("Invalid Toymaker's Trap number: " + colorName);
            }
            gameData.interaction.clearAwaitingInput();
            int chosenNumber = Integer.parseInt(colorName);
            if (ctx.guess()) {
                toymakersTrapEffectHandler.completeGuess(gameData, ctx, chosenNumber);
            } else {
                toymakersTrapEffectHandler.completeNumberChoice(gameData, ctx, chosenNumber);
            }
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.JinnieFayTokenChoice ctx) {
            handleJinnieFayTokenChoice(gameData, player, colorName, colorChoice, ctx);
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.PayAnyAmountOfLifeAsEnters ctx) {
            handlePayAnyAmountOfLifeAsEnters(gameData, colorName, ctx);
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.MasterOfPredicamentsGuessChoice ctx) {
            handleMasterOfPredicamentsGuessChoice(gameData, player, colorName, ctx);
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.StorageMatrixUntapChoice ctx) {
            handleStorageMatrixUntapChoice(gameData, colorName, ctx);
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.ActivationCounterKindChoice ctx) {
            abilityActivationService.handleCounterCostKindChosen(gameData, player, ctx, colorName);
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.VoteChoice ctx) {
            if (!ctx.options().contains(colorName)) {
                throw new IllegalArgumentException("Invalid vote for " + ctx.sourceName() + ": " + colorName);
            }
            gameData.interaction.clearAwaitingInput();
            voteEffectHandler.completeVote(gameData, player.getId(), colorName, ctx);
            if (!gameData.interaction.isAwaitingInput()) {
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.OptionChoice ctx) {
            if (!ctx.options().contains(colorName)) {
                throw new IllegalArgumentException("Invalid choice for " + ctx.sourceName() + ": " + colorName);
            }
            gameData.interaction.clearAwaitingInput();
            chooseOptionEffectHandler.completeChoice(gameData, player.getId(), colorName, ctx);
            if (!gameData.interaction.isAwaitingInput()) {
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.PrisonersDilemmaChoice ctx) {
            if (!ctx.OPTIONS.contains(colorName)) {
                throw new IllegalArgumentException("Invalid Prisoner's Dilemma choice: " + colorName);
            }
            gameData.interaction.clearAwaitingInput();
            prisonersDilemmaEffectHandler.completeChoice(gameData, colorName, ctx);
            if (!gameData.interaction.isAwaitingInput()) {
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.ZndrsplatsJudgmentChoice ctx) {
            if (!ctx.OPTIONS.contains(colorName)) {
                throw new IllegalArgumentException("Invalid Zndrsplt's Judgment choice: " + colorName);
            }
            gameData.interaction.clearAwaitingInput();
            zndrsplatsJudgmentEffectHandler.completeModeChoice(gameData, colorName, ctx);
            if (!gameData.interaction.isAwaitingInput()) {
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.EachPlayerChoosesPlanarModeChoice ctx) {
            if (!colorChoice.keys().contains(colorName)) {
                throw new IllegalArgumentException("Invalid planar mode choice: " + colorName);
            }
            gameData.interaction.clearAwaitingInput();
            eachPlayerChoosesPlanarModeEffectHandler.completeChoice(gameData, colorName, ctx, player.getId());
            if (!gameData.interaction.isAwaitingInput()) {
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }
        if (colorChoice.context() instanceof ChoiceContext.RedistributePlayerLifeTotalsChoice ctx) {
            gameData.interaction.clearAwaitingInput();
            // The new life totals are the completion's first change, so a Lich's Duel Mastery a lowered total
            // would sacrifice instead is asked about (CR 616.1) before any life total changes.
            permanentChoiceHandlerService.runAskingDeathReplacementsFirst(gameData,
                    () -> redistributeLifeTotals(gameData, colorName, ctx),
                    new GameData.ListChoiceReplay(colorChoice, colorName));
            return;
        }
        if (!colorChoice.keys().contains(colorName)) {
            throw new IllegalArgumentException("Invalid color choice: " + colorName);
        }
        CardColor color = CardColor.valueOf(colorName);
        UUID permanentId = colorChoice.permanentId();
        UUID etbTargetId = colorChoice.etbTargetId();

        gameData.interaction.clearAwaitingInput();

        Permanent perm = gameQueryService.findPermanentById(gameData, permanentId);
        if (perm == null && gameData.pendingEffectResolutionEntry != null) {
            Permanent snapshot = gameData.pendingEffectResolutionEntry.getSourcePermanentSnapshot();
            if (snapshot != null && snapshot.getId().equals(permanentId)) {
                snapshot.updateChoices(resolvingGainLink(gameData, snapshot),
                        choices -> choices.withColor(color).withColorChoiceMade(true));
            }
        }
        if (perm != null) {
            long timestamp = gameData.nextTimestamp();
            perm.updateChoices(resolvingGainLink(gameData, perm),
                    choices -> choices.withColor(color).withColorChoiceMade(true).withColorTimestamp(timestamp));

            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " chooses " + color.name().toLowerCase() + " for " , perm.getCard(), "."));
            log.info("Game {} - {} chooses {} for {}", gameData.id, player.getUsername(), color, perm.getCard().getName());

            SubtypeChoiceOnEnterEffect subtypeChoice = perm.getCard()
                    .getStaticEffects().stream()
                    .filter(SubtypeChoiceOnEnterEffect.class::isInstance)
                    .map(SubtypeChoiceOnEnterEffect.class::cast)
                    .findFirst()
                    .orElse(null);
            if (subtypeChoice != null && perm.getChosenSubtype() == null) {
                playerInputService.beginSubtypeChoice(gameData, player.getId(), perm.getId(), subtypeChoice);
                return;
            }
            // A color chosen while the source's own triggered ability resolves ("draw a card, then choose a
            // color") is the end of that ability; the entry effects must not run a second time.
            boolean chosenByResolvingEffect = gameData.pendingEffectResolutionEntry != null
                    && gameData.pendingEffectResolutionEntry.getEffectsToResolve().stream()
                    .anyMatch(ChooseColorForSourceEffect.class::isInstance);
            if (!chosenByResolvingEffect) {
                battlefieldEntryService.processCreatureETBEffects(gameData, player.getId(), perm.getCard(), etbTargetId, false);
            }
        }

        // CR 603.8 — the chosen color can immediately satisfy a state-triggered ability
        // condition (e.g. Lurebound Scarecrow controlling no permanents of the chosen color).
        stateBasedActionService.performStateBasedActions(gameData);

        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Answer to "vote an additional time?": the held vote answer is counted now, with the voter queued to
     * vote again first when they accepted (CR 701.38d).
     */
    private void handleAdditionalVoteChoice(GameData gameData, Player player, String choice,
                                            ChoiceContext.AdditionalVoteChoice offer) {
        if (!ChoiceContext.AdditionalVoteChoice.OPTIONS.contains(choice)) {
            throw new IllegalArgumentException("Invalid additional vote choice: " + choice);
        }
        gameData.interaction.clearAwaitingInput();
        PendingInteraction heldVote = votingSupport.recordAdditionalVoteDecision(
                gameData, offer, ChoiceContext.AdditionalVoteChoice.VOTE_AGAIN.equals(choice));
        interactionHandlerRegistry.beginWithoutPrompt(gameData, heldVote);
        if (heldVote instanceof PendingInteraction.MultiPermanentChoice) {
            multiPermanentChoiceHandlerServiceProvider.getObject()
                    .handleMultiplePermanentsChosen(gameData, player, offer.selectedIds());
        } else {
            handleListChoice(gameData, player, offer.answer());
        }
    }

    private void handleJinnieFayTokenChoice(GameData gameData, Player player, String choice,
                                             PendingInteraction.ColorChoice colorChoice,
                                             ChoiceContext.JinnieFayTokenChoice ctx) {
        if (!colorChoice.keys().contains(choice)) {
            throw new IllegalArgumentException("Invalid Jinnie Fay token choice: " + choice);
        }
        gameData.interaction.clearAwaitingInput();
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " chooses " + choice + " for ", ctx.sourceCard(), "."));
        // One choice covers the whole creation event as it stands, so the Cats or Dogs also replace the event's
        // simultaneous tokens (Bestial Menace) and the tokens additions put in it before Jinnie Fay applied.
        TokenCreationEvent event = JinnieFayTokenReplacementEffect.ORIGINAL_OPTION.equals(choice)
                ? ctx.event()
                : com.github.laxika.magicalvibes.service.effect.normalfx.TokenCreationReplacementSupport
                .jinnieFayEvent(ctx.event(), JinnieFayTokenReplacementEffect.CAT_OPTION.equals(choice));
        if (replacementOrderService.run(gameData, event)
                instanceof ReplacementOrderService.Outcome.Completed<TokenCreationEvent> completed) {
            inputCompletionService.end(gameData,
                    replacementEffectOrderContinuation.finishEvent(gameData, player, completed.event()));
        } else {
            inputCompletionService.publishStateAfterInput(gameData);
        }
    }

    private void redistributeLifeTotals(GameData gameData, String chosen,
                                        ChoiceContext.RedistributePlayerLifeTotalsChoice ctx) {
        redistributePlayerLifeTotalsSupport.applyChoice(gameData, chosen, ctx.choices());
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Completes the list choice answer stopped by
     * {@link PermanentChoiceHandlerService#runAskingDeathReplacementsFirst} again with the same
     * answer, once every death replacement it asked about has been chosen.
     */
    public void completeListChoiceAgainAfterDeathReplacements(GameData gameData, GameData.ListChoiceReplay replay) {
        if (replay.choice().context() instanceof ChoiceContext.RedistributePlayerLifeTotalsChoice redistribution) {
            permanentChoiceHandlerService.runAskingDeathReplacementsFirst(gameData,
                    () -> redistributeLifeTotals(gameData, replay.chosen(), redistribution), replay);
            return;
        }
        if (replay.choice().context() instanceof ChoiceContext.PayAnyAmountOfLifeAsEnters asEnters) {
            permanentChoiceHandlerService.runAskingDeathReplacementsFirst(gameData,
                    () -> payAnyAmountOfLifeAsEnters(gameData, Integer.parseInt(replay.chosen()), asEnters), replay);
            return;
        }
        throw new IllegalStateException("Not a list choice that asks death replacements first: "
                + replay.choice().context());
    }

    /**
     * The gain through which the resolving ability that asked for {@code permanent}'s choice came to it
     * ({@code StackEntry.getGainLink()}), so the choice is kept for the abilities gained with it (CR 607.5); {@code null}
     * for its own abilities and for a choice no ability of it is resolving to make ("as this enters").
     */
    public static String resolvingGainLink(GameData gameData, Permanent permanent) {
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        return resolving != null && permanent.getId().equals(resolving.getSourcePermanentId())
                ? resolving.getGainLink() : null;
    }

    private void handleSagaChapterCounterAssignment(
            GameData gameData, Player player, String numberText,
            PendingInteraction.ColorChoice colorChoice,
            ChoiceContext.SagaChapterCounterAssignment ctx) {
        if (!colorChoice.keys().contains(numberText)) {
            throw new IllegalArgumentException("Invalid counter assignment: " + numberText);
        }

        int chosen = Integer.parseInt(numberText);
        UUID targetId = ctx.targetIds().get(ctx.nextTargetIndex());
        java.util.Map<UUID, Integer> assignments = new java.util.LinkedHashMap<>(ctx.assignments());
        assignments.put(targetId, chosen);
        int assigned = assignments.values().stream().mapToInt(Integer::intValue).sum();
        int nextTargetIndex = ctx.nextTargetIndex() + 1;

        if (nextTargetIndex < ctx.targetIds().size()) {
            gameData.interaction.clearAwaitingInput();
            ChoiceContext.SagaChapterCounterAssignment next =
                    new ChoiceContext.SagaChapterCounterAssignment(
                            ctx.sourceCard(), ctx.controllerId(), ctx.effects(), ctx.sourcePermanentId(),
                            ctx.chapterName(), ctx.counterType(), ctx.targetIds(), assignments, ctx.total(),
                            nextTargetIndex, ctx.triggerRecord());
            playerInputService.beginSagaChapterCounterAssignmentChoice(gameData, player.getId(), next);
            inputCompletionService.publishStateAfterInput(gameData);
            return;
        }

        if (assigned != ctx.total()) {
            throw new IllegalStateException("Counter assignments must total " + ctx.total());
        }

        gameData.interaction.clearAwaitingInput();
        // The chapter ability the stack door parked goes on the stack with its targets and its division announced.
        triggeredAbilityStackService.finishParked(gameData, ctx.triggerRecord(), entry -> {
            entry.setNonTargeting(false);
            entry.announceDamageAssignments(assignments);
            entry.setDeclaredTargetIds(ctx.targetIds());
        });
        gameLogService.append(gameData, GameLog.cardThen(ctx.sourceCard(),
                "'s chapter " + ctx.chapterName() + " counter distribution is set."));
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    private void handleCounterDistributionAssignment(
            GameData gameData, Player player, String numberText,
            PendingInteraction.ColorChoice colorChoice,
            ChoiceContext.CounterDistributionAssignment ctx) {
        if (!colorChoice.keys().contains(numberText)) {
            throw new IllegalArgumentException("Invalid counter assignment: " + numberText);
        }

        applyCounterDistributionAssignment(gameData, player, Integer.parseInt(numberText), ctx);
    }

    /** Records the amount chosen for the next target of a division and continues or completes it. */
    public void applyCounterDistributionAssignment(
            GameData gameData, Player player, int chosen,
            ChoiceContext.CounterDistributionAssignment ctx) {
        UUID targetId = ctx.targetIds().get(ctx.nextTargetIndex());
        java.util.Map<UUID, Integer> assignments = new java.util.LinkedHashMap<>(ctx.assignments());
        assignments.put(targetId, chosen);
        int assigned = assignments.values().stream().mapToInt(Integer::intValue).sum();
        int nextTargetIndex = ctx.nextTargetIndex() + 1;

        if (nextTargetIndex < ctx.targetIds().size()) {
            gameData.interaction.clearAwaitingInput();
            ChoiceContext.CounterDistributionAssignment next = ctx.withProgress(assignments, nextTargetIndex);
            playerInputService.beginCounterDistributionAssignmentChoice(gameData, player.getId(), next);
            inputCompletionService.publishStateAfterInput(gameData);
            return;
        }

        if (ctx.allowsPartialDistribution()
                ? assigned <= 0 || assigned > ctx.total()
                : assigned != ctx.total()) {
            throw new IllegalStateException(ctx.allowsPartialDistribution()
                    ? "Counter assignments must not exceed " + ctx.total()
                    : "Counter assignments must total " + ctx.total());
        }

        gameData.interaction.clearAwaitingInput();
        if (ctx.spellCast() instanceof PermanentChoiceContext.CastStepTargets castStep) {
            castSessionServiceProvider.getObject().answerDivision(gameData, assignments, castStep);
            return;
        }
        if (ctx.stackEntryId() != null) {
            stackedDividedDamageTriggerService.announceDivision(gameData, ctx.stackEntryId(), assignments);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        // The ability the stack door parked for its targets and division goes on the stack through the door with the
        // targets and division announced (CR 601.2d via CR 603.3d).
        StackEntry announced = StackEntry.carrier(ctx.sourceCard(), ctx.controllerId(),
                ctx.sourceCard().getName() + "'s ability", new java.util.ArrayList<>(ctx.effects()), 0, null,
                ctx.sourcePermanentId(), assignments, null, List.of(),
                ctx.entryTargetIds() != null ? ctx.entryTargetIds() : ctx.targetIds());
        if (ctx.entryTargetGroupSizes() != null) {
            announced.setTargetGroupSizes(ctx.entryTargetGroupSizes());
        }
        Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        Permanent sourceSnapshot = null;
        if (source != null) {
            sourceSnapshot = new Permanent(source);
            sourceSnapshot.setCard(permanentRemovalService.snapshotEffectivePermanentCard(gameData, source));
            sourceSnapshot.setLastKnownPower(gameQueryService.getEffectivePower(gameData, source));
            sourceSnapshot.setLastKnownToughness(gameQueryService.getEffectiveToughness(gameData, source));
            sourceSnapshot.setLastKnownColors(Set.copyOf(gameQueryService.getEffectiveColors(gameData, source)));
        }
        Permanent announcedSourceSnapshot = sourceSnapshot;
        triggeredAbilityStackService.finishParked(gameData, ctx.triggerRecord(), ctx.sourceCard(), parked -> {
            parked.replaceEffectsToResolve(announced.getEffectsToResolve());
            parked.adoptChosenTargets(announced);
            if (announcedSourceSnapshot != null) {
                parked.setSourcePermanentSnapshot(announcedSourceSnapshot);
            }
        });
        gameLogService.append(gameData, GameLog.cardThen(ctx.sourceCard(),
                ctx.counterType() == null ? "'s damage division is set." : "'s counter distribution is set."));
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    private void handlePayAnyAmountOfLifeAsEnters(GameData gameData, String numberName,
                                                  ChoiceContext.PayAnyAmountOfLifeAsEnters ctx) {
        PendingInteraction.ColorChoice active =
                gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        if (active == null || !active.keys().contains(numberName)) {
            throw new IllegalArgumentException("Invalid life payment: " + numberName);
        }
        int paid = Integer.parseInt(numberName);

        gameData.interaction.clearAwaitingInput();

        if (paid > 0) {
            // The payment is this answer's first change, so a Lich's Duel Mastery it would sacrifice (paying life is
            // losing it, CR 119.4) is asked about before any life is paid (CR 616.1), and the answer is completed
            // again after.
            permanentChoiceHandlerService.runAskingDeathReplacementsFirst(gameData,
                    () -> payAnyAmountOfLifeAsEnters(gameData, paid, ctx),
                    new GameData.ListChoiceReplay(active, numberName));
            return;
        }
        payAnyAmountOfLifeAsEnters(gameData, paid, ctx);
    }

    /**
     * Pays the life chosen as the permanent enters ({@code ctx.controllerId()} chose it) and goes on with its entering.
     * Closes the death replacement window after the payment, since nothing after it may happen twice.
     */
    private void payAnyAmountOfLifeAsEnters(GameData gameData, int paid,
                                            ChoiceContext.PayAnyAmountOfLifeAsEnters ctx) {
        Permanent perm = gameQueryService.findPermanentById(gameData, ctx.permanentId());
        if (perm != null) {
            perm.setChosenNumber(paid);
        }

        if (paid > 0) {
            lifeSupport.applyLifePayment(gameData, ctx.controllerId(), paid, ctx.card().getName());
            gameData.deathReplacementsCanRerunEffect = false;
        }

        String playerName = gameData.playerIdToName.get(ctx.controllerId());
        gameLogService.append(gameData, GameLog.textCardText(
                playerName + " pays " + paid + " life for ", ctx.card(), "."));
        log.info("Game {} - {} pays {} life for {}", gameData.id, playerName, paid, ctx.card().getName());

        // The life payment deferred the permanent's ETB triggers (skipped while input was pending).
        battlefieldEntryService.processCreatureETBEffects(gameData, ctx.controllerId(), ctx.card(),
                ctx.targetId(), ctx.wasCastFromHand(), ctx.etbMode(), ctx.kicked());

        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
        }
    }

    private void handleStorageMatrixUntapChoice(GameData gameData, String typeName,
                                                ChoiceContext.StorageMatrixUntapChoice ctx) {
        com.github.laxika.magicalvibes.model.filter.PermanentPredicate restrict = switch (typeName) {
            case "ARTIFACT" -> new com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate();
            case "CREATURE" -> new com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate();
            case "LAND" -> new com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate();
            default -> throw new IllegalArgumentException("Invalid Storage Matrix untap choice: " + typeName);
        };

        gameData.interaction.clearAwaitingInput();

        String playerName = gameData.playerIdToName.get(ctx.playerId());
        String logEntry = playerName + " chooses " + typeName.toLowerCase() + " (Storage Matrix): only "
                + typeName.toLowerCase() + " permanents untap this step.";
        gameLogService.append(gameData, GameLog.text(logEntry));
        log.info("Game {} - {} chooses {} for Storage Matrix untap", gameData.id, playerName, typeName);

        turnProgressionService.resumeStorageMatrixUntap(gameData, ctx.playerId(), restrict);
    }

    private void handleMasterOfPredicamentsGuessChoice(
            GameData gameData, Player player, String guess,
            ChoiceContext.MasterOfPredicamentsGuessChoice ctx) {
        boolean guessedGreater;
        String greaterOption = "Greater than " + ctx.guessThreshold();
        String lesserOption = ctx.guessThreshold() + " or less";
        if (greaterOption.equals(guess)) {
            guessedGreater = true;
        } else if (lesserOption.equals(guess)) {
            guessedGreater = false;
        } else {
            throw new IllegalStateException("Invalid guess: " + guess);
        }

        gameData.interaction.clearAwaitingInput();
        gameLogService.append(gameData, GameLog.text(
                player.getUsername() + " guesses whether the chosen card's mana value is greater than "
                        + ctx.guessThreshold() + "."));

        boolean actualGreater = gameData.manaValueOf(ctx.selectedCard()) > ctx.guessThreshold();
        if (actualGreater != guessedGreater && !ctx.selectedCard().hasType(CardType.LAND)) {
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    ctx.selectedCard(),
                    ctx.controllerId(),
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(
                            false, null, ctx.incorrectGuessDeclineEffect())),
                    GameText.plain("Cast the chosen card without paying its mana cost?")));
            playerInputService.processNextMayAbility(gameData);
            return;
        }

        queueGuessFollowUp(gameData, ctx.incorrectGuessDeclineEffect());
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    private void queueGuessFollowUp(GameData gameData, CardEffect followUp) {
        if (followUp == null || gameData.pendingEffectResolutionEntry == null) {
            return;
        }
        gameData.pendingEffectResolutionEntry.insertEffectsToResolve(
                gameData.pendingEffectResolutionIndex, List.of(followUp));
    }

    public void handleMultiZoneExileCardsChosen(GameData gameData, Player player, List<UUID> cardIds) {
        if (gameData.interaction.activeInteraction(PendingInteraction.MultiZoneExileChoice.class) == null) {
            throw new IllegalStateException("Not awaiting multi-zone exile choice");
        }
        PendingInteraction.MultiZoneExileChoice ctx =
                gameData.interaction.activeInteraction(PendingInteraction.MultiZoneExileChoice.class);
        if (ctx == null || !player.getId().equals(ctx.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }

        // Validate selected card IDs against valid set
        List<UUID> validIds = ctx.validCardIds();
        if (cardIds.size() > ctx.maxCount()) {
            throw new IllegalStateException("Choose at most " + ctx.maxCount() + " cards");
        }
        if (cardIds.stream().distinct().count() != cardIds.size()) {
            throw new IllegalStateException("A card cannot be chosen more than once");
        }
        for (UUID id : cardIds) {
            if (!validIds.contains(id)) {
                throw new IllegalStateException("Invalid card ID: " + id);
            }
        }
        if (cardIds.size() > ctx.maxCount()) {
            throw new IllegalStateException("Too many cards selected");
        }
        if (new java.util.HashSet<>(cardIds).size() != cardIds.size()) {
            throw new IllegalStateException("A card cannot be selected more than once");
        }

        gameData.interaction.clearAwaitingInput();

        UUID targetPlayerId = ctx.targetPlayerId();
        UUID controllerId = ctx.controllerId();
        String cardName = ctx.cardName();
        String controllerName = gameData.playerIdToName.get(controllerId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);

        Set<UUID> selectedIds = new java.util.HashSet<>(cardIds);
        if (ctx.exileAllMatchingGraveyardCards()) {
            gameData.playerGraveyards.getOrDefault(targetPlayerId, List.of()).stream()
                    .filter(card -> validIds.contains(card.getId()))
                    .map(Card::getId).forEach(selectedIds::add);
        }
        int exiledCount = 0;
        int handExiledCount = 0;
        List<UUID> exiledIds = new java.util.ArrayList<>();

        // Remove selected cards from hand
        List<Card> hand = gameData.playerHands.get(targetPlayerId);
        if (hand != null) {
            List<Card> toExile = hand.stream().filter(c -> selectedIds.contains(c.getId())).toList();
            hand.removeAll(toExile);
            for (Card card : toExile) {
                addSelectedMultiZoneExileCard(gameData, ctx, targetPlayerId, card);
            }
            exiledCount += toExile.size();
            toExile.forEach(card -> exiledIds.add(card.getId()));
            handExiledCount = toExile.size();
        }

        // Remove selected cards from graveyard
        List<Card> graveyard = gameData.playerGraveyards.get(targetPlayerId);
        if (graveyard != null) {
            List<Card> toExile = graveyard.stream().filter(c -> selectedIds.contains(c.getId())).toList();
            permanentRemovalService.removeCardsFromGraveyardForExile(gameData, targetPlayerId, toExile);
            for (Card card : toExile) {
                addSelectedMultiZoneExileCard(gameData, ctx, targetPlayerId, card);
            }
            exiledCount += toExile.size();
            toExile.forEach(card -> exiledIds.add(card.getId()));
        }

        // Remove selected cards from library
        List<Card> library = gameData.playerDecks.get(targetPlayerId);
        if (library != null) {
            List<Card> toExile = library.stream().filter(c -> selectedIds.contains(c.getId())).toList();
            library.removeAll(toExile);
            for (Card card : toExile) {
                addSelectedMultiZoneExileCard(gameData, ctx, targetPlayerId, card);
            }
            exiledCount += toExile.size();
            toExile.forEach(card -> exiledIds.add(card.getId()));
        }

        // Shuffle the target player's library, unless the resolving spell shuffles it itself afterwards
        // (Reap Intellect), so that player shuffles only once.
        boolean shuffledLaterByEffect = isTargetPlayerShuffleStillPending(gameData);
        boolean shuffles = ctx.shufflesLibrary() && !shuffledLaterByEffect;
        if (library != null && shuffles) {
            LibraryShuffleHelper.shuffleLibrary(gameData, targetPlayerId);
        }
        if (ctx.recordsExileStep() && exiledCount > 0 && gameData.pendingEffectResolutionEntry != null) {
            gameData.pendingEffectResolutionEntry.addToStep(StepKind.EXILE, StepOutcome
                    .ofObjects(exiledIds, List.of(targetPlayerId))
                    .withFromHand(handExiledCount));
        }

        String exileLog = controllerName + " exiles " + exiledCount + " card" + (exiledCount != 1 ? "s" : "")
                + " named \"" + cardName + "\" from " + targetName + "'s " + multiZoneExileSourceText(ctx) + "."
                + (shuffles ? " " + targetName + " shuffles their library." : "");
        gameLogService.append(gameData, GameLog.text(exileLog));
        log.info("Game {} - {} exiled {} card(s) named \"{}\" from {}'s zones",
                gameData.id, controllerName, exiledCount, cardName, targetName);

        if (ctx.followUpEffect() != null && gameData.pendingEffectResolutionEntry != null) {
            gameData.pendingEffectResolutionEntry.setEventValue(handExiledCount);
            gameData.pendingEffectResolutionEntry.insertEffectsToResolve(
                    gameData.pendingEffectResolutionIndex, List.of(ctx.followUpEffect()));
        }

        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    private boolean isTargetPlayerShuffleStillPending(GameData gameData) {
        StackEntry pending = gameData.pendingEffectResolutionEntry;
        if (pending == null) {
            return false;
        }
        List<CardEffect> effects = pending.getEffectsToResolve();
        return effects.subList(Math.min(gameData.pendingEffectResolutionIndex, effects.size()), effects.size())
                .stream().anyMatch(effect -> effect instanceof ShuffleLibraryEffect shuffle && shuffle.targetPlayer());
    }

    /** The zones the cards of a multi-zone exile choice could come from, as its log names them. */
    private static String multiZoneExileSourceText(PendingInteraction.MultiZoneExileChoice ctx) {
        Set<Zone> zones = ctx.searchedZones().zones();
        if (zones.isEmpty()) {
            // No search to show: only a choice that shuffles the library could have found a card there.
            return ctx.shufflesLibrary() ? "hand, graveyard, and library" : "hand and graveyard";
        }
        List<String> names = java.util.stream.Stream.of(Zone.HAND, Zone.GRAVEYARD, Zone.LIBRARY)
                .filter(zones::contains)
                .map(zone -> zone.name().toLowerCase(java.util.Locale.ROOT))
                .toList();
        return switch (names.size()) {
            case 1 -> names.getFirst();
            case 2 -> names.getFirst() + " and " + names.getLast();
            default -> names.get(0) + ", " + names.get(1) + ", and " + names.get(2);
        };
    }

    private void addSelectedMultiZoneExileCard(GameData gameData,
                                                PendingInteraction.MultiZoneExileChoice ctx,
                                                UUID ownerId, Card card) {
        if (ctx.sourcePermanentId() == null) {
            gameData.addToExile(ownerId, card);
        } else {
            gameData.addToExile(ownerId, card, ctx.sourcePermanentId());
        }
    }
}
