package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DrawReplacementKind;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.effect.PlayWithTopCardRevealedEffect;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.MiracleCast;
import com.github.laxika.magicalvibes.model.MiracleCost;
import com.github.laxika.magicalvibes.model.PendingCardDraw;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CounterDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentExtraDrawsRedirectedEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentDrawTwoOrMoreReplacedEffect;
import com.github.laxika.magicalvibes.model.effect.QuantumRiddlerDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsMayPlayThisTurnDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsChooseOneToHandDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.DrawFromBottomOfLibraryEffect;
import com.github.laxika.magicalvibes.service.effect.DredgeSupport;
import com.github.laxika.magicalvibes.service.effect.MaroGoneNutsSupport;
import com.github.laxika.magicalvibes.model.effect.DrawRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.EmptyLibraryDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.EmptyHandDrawExtraCardAndLoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardFaceDownInsteadOfDrawReplacement;
import com.github.laxika.magicalvibes.model.effect.FirstNonDrawStepDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterNextDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectDrawsEffect;
import com.github.laxika.magicalvibes.model.effect.ReplaceSingleDrawEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardsCreaturesToHandDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCreatureToGraveyardElseDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SkipDrawsEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.model.effect.MiracleRevealEffect;
import com.github.laxika.magicalvibes.model.effect.RevealDrawnCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnFromGraveyardInsteadOfDrawEffect;
import com.github.laxika.magicalvibes.model.effect.UbaMaskDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.WinGameOnEmptyLibraryDrawEffect;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentControlSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PlayerInteractionSupport;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.outcome.LossOutcome;
import com.github.laxika.magicalvibes.service.outcome.LossReason;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DrawService {

    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.AmountEvaluationService amountEvaluationService;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private DepartureService departureService;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private TriggeredAbilityStackService triggeredAbilityStackService;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.LibrarySearchSupport librarySearchSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.EffectResolutionService effectResolutionService;
    private final GameQueryService gameQueryService;
    private final ExileService exileService;
    private final GameLogService gameLogService;
    private final GameOutcomeService gameOutcomeService;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    // @Lazy to break the constructor cycle DrawService → InteractionHandlerRegistry →
    // (graveyard/card choice handlers) → DrawService.
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PlayerInteractionSupport playerInteractionSupport;
    // @Lazy: handler → InputCompletionService → … can reach back into draw/resolution paths.
    private final LifeSupport lifeSupport;
    private final GraveyardService graveyardService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final PermanentControlSupport permanentControlSupport;
    private final PredicateEvaluationService predicateEvaluationService;

    private static final CreateTokenEffect HULLBREACHER_TREASURE = CreateTokenEffect.ofTreasureToken(1);
    private final GrantedTriggeredAbilitySupport grantedTriggeredAbilitySupport;
    private final DredgeSupport dredgeSupport;

    public DrawService(GameQueryService gameQueryService,
                       ExileService exileService,
                       GameLogService gameLogService,
                       GameOutcomeService gameOutcomeService,
                       TriggeredAbilityQueueService triggeredAbilityQueueService,
                       @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                       @Lazy PlayerInteractionSupport playerInteractionSupport,
                       @Lazy LifeSupport lifeSupport,
                       @Lazy GraveyardService graveyardService,
                       ConditionEvaluationService conditionEvaluationService,
                       @Lazy PermanentControlSupport permanentControlSupport,
                       GrantedTriggeredAbilitySupport grantedTriggeredAbilitySupport,
                       DredgeSupport dredgeSupport,
                       @Lazy PredicateEvaluationService predicateEvaluationService) {
        this.gameQueryService = gameQueryService;
        this.exileService = exileService;
        this.gameLogService = gameLogService;
        this.gameOutcomeService = gameOutcomeService;
        this.triggeredAbilityQueueService = triggeredAbilityQueueService;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.playerInteractionSupport = playerInteractionSupport;
        this.lifeSupport = lifeSupport;
        this.graveyardService = graveyardService;
        this.conditionEvaluationService = conditionEvaluationService;
        this.permanentControlSupport = permanentControlSupport;
        this.grantedTriggeredAbilitySupport = grantedTriggeredAbilitySupport;
        this.dredgeSupport = dredgeSupport;
        this.predicateEvaluationService = predicateEvaluationService;
    }

    public void resolveDrawCard(GameData gameData, UUID playerId) {
        resolveDrawCards(gameData, playerId, 1);
    }

    /** Resolves a draw after the controller chose its one-based position in the library. */
    public void resolveDrawCardFromLibraryPosition(GameData gameData, UUID playerId, int position) {
        performDrawCardAtPosition(gameData, playerId, position - 1);
    }

    public void resolveDrawCards(GameData gameData, UUID playerId, int amount) {
        resolveDrawCards(gameData, playerId, amount, replacementsAppliedByResolvingPayload(gameData));
    }

    /**
     * The replacements that already applied to the event a draw the resolving entry makes is part of: the resolving
     * entry is a draw replacement's payload, whose draws are draws of the modified event (CR 614.5); else none.
     */
    private static Set<UUID> replacementsAppliedByResolvingPayload(GameData gameData) {
        StackEntry resolving = gameData.resolvingEntry;
        return resolving != null && resolving.isDrawReplacement() ? resolving.getDrawReplacementsApplied() : Set.of();
    }

    /**
     * Performs one instruction to draw {@code amount} cards, of an event {@code appliedReplacements} already modified
     * (CR 614.5). The effects that modify the number of cards apply to the instruction before any of its draws is
     * considered (CR 121.2a), and again after each other one that changed it (CR 616.1f).
     */
    private void resolveDrawCards(GameData gameData, UUID playerId, int amount, Set<UUID> appliedReplacements) {
        if (amount <= 0) {
            return;
        }
        if (drawChoicePending(gameData)) {
            // The instruction waits whole: its replacements apply as it is performed, the drawer choosing among
            // Alms Collectors of different opponents then (CR 616.1).
            gameData.pendingCardDraws.addLast(
                    PendingCardDraw.instruction(playerId, amount, appliedReplacements));
            return;
        }

        List<Permanent> riddlers = findQuantumRiddlerDrawReplacementSources(gameData, playerId, appliedReplacements);
        List<OpponentSource> collectors = amount >= 2
                ? opponentDrawTwoOrMoreReplacementSources(gameData, playerId, appliedReplacements) : List.of();
        if (collectors.size() + (riddlers.isEmpty() ? 0 : 1) > 1) {
            Map<String, DrawOption> options = new LinkedHashMap<>();
            if (!riddlers.isEmpty()) {
                putSourceOption(options, riddlers.getFirst());
            }
            for (OpponentSource collector : collectors) {
                String name = collector.card().getName() + " ("
                        + gameData.playerIdToName.get(collector.controllerId()) + ")";
                options.put(name, DrawOption.plain(name, collector.sourcePermanentId()));
            }
            beginDrawReplacementSourceChoice(gameData, playerId, options,
                    PendingCardDraw.instruction(playerId, amount, appliedReplacements));
            return;
        }
        if (!riddlers.isEmpty()) {
            applyQuantumRiddler(gameData, playerId, amount, appliedReplacements, riddlers.getFirst());
            return;
        }
        if (!collectors.isEmpty()) {
            resolveOpponentDrawTwoOrMoreReplacement(gameData, playerId, appliedReplacements, collectors.getFirst());
            return;
        }
        beforeWaitingDraws(gameData, () -> performDraws(gameData, playerId, amount, appliedReplacements));
    }

    /** {@code applied} with {@code sourceId}, a replacement that applies to the event now, added (CR 614.5). */
    private static Set<UUID> applying(Set<UUID> applied, UUID sourceId) {
        Set<UUID> all = new java.util.HashSet<>(applied);
        all.add(sourceId);
        return Set.copyOf(all);
    }

    /**
     * What no longer applies to the draws {@code sourceId}'s replacement makes of {@code playerId}'s current draw
     * (CR 614.5): itself, what already applied to the event the draw is part of, and what was declined for it.
     */
    private static Set<UUID> applyingToCurrentDraw(GameData gameData, UUID playerId, UUID sourceId) {
        Set<UUID> applied = new java.util.HashSet<>(
                gameData.drawReplacementsAppliedToCurrentDraw.getOrDefault(playerId, Set.of()));
        applied.addAll(gameData.declinedDrawReplacementSources.getOrDefault(playerId, Set.of()));
        return applying(applied, sourceId);
    }

    /** Quantum Riddler's "you draw that many cards plus one instead". */
    private void applyQuantumRiddler(GameData gameData, UUID playerId, int amount, Set<UUID> appliedReplacements,
                                     Permanent quantumRiddler) {
        String playerName = gameData.playerIdToName.get(playerId);
        gameLogService.append(gameData, GameLog.builder().text(playerName + " draws one additional card with ")
                .ref(FaceDownVisibility.ref(gameData, quantumRiddler)).text(".").build());
        log.info("Game {} - {} draws one additional card with {}",
                gameData.id, playerName, quantumRiddler.getCard().getName());
        resolveDrawCards(gameData, playerId, amount + 1, applying(appliedReplacements, quantumRiddler.getId()));
    }

    /**
     * Runs {@code draws}, draws that come before every draw waiting now: whatever they leave waiting themselves goes
     * ahead of those.
     */
    private void beforeWaitingDraws(GameData gameData, Runnable draws) {
        List<PendingCardDraw> laterDraws = new ArrayList<>(gameData.pendingCardDraws);
        gameData.pendingCardDraws.clear();
        try {
            draws.run();
        } finally {
            if (gameData.status != GameStatus.FINISHED) {
                gameData.pendingCardDraws.addAll(laterDraws);
            }
        }
    }

    /** Performs the individual draws of an instruction whose number of cards is settled (CR 121.2). */
    private void performDraws(GameData gameData, UUID playerId, int drawAmount, Set<UUID> appliedReplacements) {
        for (int i = 0; i < drawAmount && gameData.status != GameStatus.FINISHED; i++) {
            resolveDrawCardInternal(gameData, playerId, appliedReplacements);
            if (i + 1 < drawAmount && !drawChoicePending(gameData)) {
                logIntermediateRevealedTopCard(gameData, playerId);
            }
            if (drawChoicePending(gameData)) {
                for (int remaining = i + 1; remaining < drawAmount; remaining++) {
                    gameData.pendingCardDraws.addLast(PendingCardDraw.single(playerId, appliedReplacements));
                }
                beginPausingDrawMayAbility(gameData);
                break;
            }
        }
    }

    /**
     * Whether a static ability reveals the top card of {@code drawingPlayerId}'s library to everyone (its controller's
     * own "play with the top card of your library revealed" or one revealing every player's). Read-only, so the caller
     * runs it in one query scope rather than fingerprinting the board for every permanent it judges.
     */
    private boolean topCardRevealedByStaticAbility(GameData gameData, UUID drawingPlayerId) {
        for (GameQueryService.ActiveStaticEffect<PlayWithTopCardRevealedEffect> active
                : gameQueryService.activeStaticEffects(gameData, PlayWithTopCardRevealedEffect.class)) {
            Permanent permanent = active.source();
            if (permanent.isFaceDown() || gameQueryService.hasLostPrintedAbilities(gameData, permanent)) {
                continue;
            }
            if (active.effect().allPlayers() || active.controllerId().equals(drawingPlayerId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Between the draws of a multi-card instruction no game state is broadcast, so a library top card
     * that a static ability reveals to everyone is announced in the game log as it becomes the top card.
     */
    private void logIntermediateRevealedTopCard(GameData gameData, UUID drawingPlayerId) {
        List<Card> deck = gameData.playerDecks.get(drawingPlayerId);
        if (deck == null || deck.isEmpty() || gameData.status == GameStatus.FINISHED) {
            return;
        }
        if (!gameQueryService.withQueryScope(gameData, () -> topCardRevealedByStaticAbility(gameData, drawingPlayerId))) {
            return;
        }
        String playerName = gameData.playerIdToName.get(drawingPlayerId);
        gameLogService.append(gameData, GameLog.builder()
                .text("The top card of " + playerName + "'s library is revealed: ")
                .card(deck.getFirst())
                .text(".")
                .build());
    }

    /** Continues an already adjusted draw instruction after its current replacement is answered. */
    public void resumePendingCardDraws(GameData gameData) {
        while (!gameData.pendingCardDraws.isEmpty() && !drawChoicePending(gameData)
                && gameData.status != GameStatus.FINISHED) {
            PendingCardDraw next = gameData.pendingCardDraws.removeFirst();
            UUID playerId = next.playerId();
            if (next.endsModifiedEvent()) {
                gameData.drawEventDepth--;
            } else if (next.lifeLossSource() != null) {
                loseLifeForReplacedDraw(gameData, playerId, next.lifeLossSource());
            } else if (next.isInstruction()) {
                resolveDrawCards(gameData, playerId, next.instructionAmount(), next.appliedReplacements());
            } else {
                resolveDrawCardInternal(gameData, playerId, next.appliedReplacements());
            }
        }
    }

    /** Opens the optional "as you draw it" choice that paused the draw instruction, if it is not open yet. */
    private void beginPausingDrawMayAbility(GameData gameData) {
        if (gameData.interaction.isAwaitingInput() || gameData.pendingMayAbilities.isEmpty()) {
            return;
        }
        PendingMayAbility next = gameData.pendingMayAbilities.getFirst();
        if (next.effects().stream().noneMatch(CardEffect::pausesDrawInstruction)) {
            return;
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.MayAbilityChoice(
                next.choicePlayerId() != null ? next.choicePlayerId() : next.controllerId(),
                next.description(), next.manaCost()));
    }

    private boolean drawChoicePending(GameData gameData) {
        return !gameData.pendingCommanderZoneMoves.isEmpty() || gameData.interaction.isAwaitingInput()
                || drawReplacementResolutionPending(gameData) || gameData.pendingMayAbilities.stream()
                .flatMap(pending -> pending.effects().stream()).anyMatch(CardEffect::pausesDrawInstruction);
    }

    /**
     * Whether a draw replacement's payload stopped for an answer before it finished: the draws after the one it
     * replaced wait until it has (CR 121.6b).
     */
    public static boolean drawReplacementResolutionPending(GameData gameData) {
        StackEntry pending = gameData.pendingEffectResolutionEntry;
        return (pending != null && pending.isDrawReplacement())
                || gameData.parkedOuterResolutions.stream().anyMatch(parked -> parked.entry().isDrawReplacement());
    }

    /**
     * Performs one draw of an instruction through its replacement effects. {@code appliedReplacements} are the cards
     * whose replacements already applied to the event it is part of (a draw a replacement's payload makes): they don't
     * apply to it again (CR 614.5), and it isn't the draw an instruction asked for (CR 614.6).
     */
    private void resolveDrawCardInternal(GameData gameData, UUID playerId, Set<UUID> appliedReplacements) {
        gameData.declinedDrawReplacementSources.remove(playerId);
        if (appliedReplacements.isEmpty()) {
            gameData.drawReplacementsAppliedToCurrentDraw.remove(playerId);
        } else {
            gameData.drawReplacementsAppliedToCurrentDraw.put(playerId, Set.copyOf(appliedReplacements));
        }
        gameData.pendingDrawFirstDrawStepFlags.remove(playerId);
        gameData.pendingDrawExtraRedirectsApplied.remove(playerId);
        resolveCurrentDrawCard(gameData, playerId, null);
    }

    /** Continues the same draw, allowing each other optional replacement to be considered. */
    public void continueDrawAfterDecliningReplacement(GameData gameData, UUID playerId, UUID sourceCardId) {
        gameData.declinedDrawReplacementSources
                .computeIfAbsent(playerId, ignored -> new java.util.HashSet<>()).add(sourceCardId);
        resolveCurrentDrawCard(gameData, playerId, gameData.pendingDrawFirstDrawStepFlags.get(playerId));
    }

    /**
     * Whether {@code card}'s replacement had its opportunity on the player's current draw: declined for it, or applied
     * to the event it is part of (CR 614.5).
     */
    private boolean drawReplacementDeclined(GameData gameData, UUID playerId, Card card) {
        return gameData.declinedDrawReplacementSources.getOrDefault(playerId, java.util.Set.of())
                .contains(card.getId())
                || gameData.drawReplacementsAppliedToCurrentDraw.getOrDefault(playerId, Set.of()).contains(card.getId());
    }

    /** Whether {@code permanent}'s replacement already applied to the event {@code playerId}'s draw is part of (CR 614.5). */
    private boolean drawReplacementApplied(GameData gameData, UUID playerId, Permanent permanent) {
        return gameData.drawReplacementsAppliedToCurrentDraw.getOrDefault(playerId, Set.of())
                .contains(permanent.getId());
    }

    /**
     * Continues the pending draw through the remaining replacement effects after dredge is declined: no card's dredge
     * applies to it then.
     */
    public void continueDrawAfterDecliningDredge(GameData gameData, UUID playerId) {
        Set<UUID> declined = gameData.declinedDrawReplacementSources
                .computeIfAbsent(playerId, ignored -> new java.util.HashSet<>());
        dredgeCards(gameData, playerId).forEach(card -> declined.add(card.getId()));
        resolveCurrentDrawCard(gameData, playerId, gameData.pendingDrawFirstDrawStepFlags.get(playerId));
    }

    /**
     * Performs one draw through the replacement effects that apply to it. A draw performed while another is (one a
     * replacement effect made instead of it) is one level deeper in {@link GameData#drawEventDepth}.
     */
    private void resolveCurrentDrawCard(GameData gameData, UUID playerId, Boolean originalFirstDrawStepDraw) {
        gameData.drawEventDepth++;
        try {
            resolveCurrentDrawCardInEvent(gameData, playerId, originalFirstDrawStepDraw);
        } finally {
            gameData.drawEventDepth--;
        }
    }

    private void resolveCurrentDrawCardInEvent(GameData gameData, UUID playerId, Boolean originalFirstDrawStepDraw) {
        if (preventDrawIfNeeded(gameData, playerId)) {
            return;
        }

        boolean firstDrawStepDraw = originalFirstDrawStepDraw != null
                ? originalFirstDrawStepDraw : markFirstDrawStepDraw(gameData, playerId);
        gameData.pendingDrawFirstDrawStepFlags.put(playerId, firstDrawStepDraw);

        if (isDrawSkipped(gameData, playerId)) {
            if (!beginDrawReplacementChoiceIfSeveralApply(gameData, playerId, firstDrawStepDraw)) {
                skipDraw(gameData, playerId);
            }
            return;
        }

        if (beginDrawReplacementChoiceIfSeveralApply(gameData, playerId, firstDrawStepDraw)) {
            return;
        }

        if (resolveEmptyLibraryDrawReplacement(gameData, playerId)) {
            return;
        }

        Map<String, Permanent> exileReplacementSources = collectExileReplacementSources(gameData, playerId, false);
        if (!exileReplacementSources.isEmpty()) {
            applyExileDrawReplacement(gameData, playerId, exileReplacementSources.values().iterator().next());
            return;
        }

        Map<String, DrawOption> nextDrawOptions = collectNextDrawReplacementOptions(gameData, playerId);
        if (!nextDrawOptions.isEmpty()) {
            applyNextDrawReplacement(gameData, playerId, nextDrawOptions.values().iterator().next().id());
            return;
        }

        Map<String, DrawOption> staticDrawOptions = collectStaticDrawReplacementOptions(gameData, playerId);
        if (!staticDrawOptions.isEmpty()) {
            applyStaticDrawReplacement(gameData, playerId, staticDrawOptions.values().iterator().next().id());
            return;
        }

        if (findReturnFromGraveyardInsteadOfDrawSource(gameData, playerId) != null) {
            resolveReturnFromGraveyardInsteadOfDraw(gameData, playerId);
            return;
        }

        // Sages of the Anima — "If you would draw a card, instead reveal the top three cards of your
        // library. Put all creature cards revealed this way into your hand and the rest on the bottom of
        // your library in any order." Mandatory replacement for the drawing controller.
        Permanent revealCreaturesSource = findRevealCreaturesDrawReplacementSource(gameData, playerId);
        if (revealCreaturesSource != null) {
            resolveRevealCreaturesDrawReplacement(gameData, playerId, revealCreaturesSource);
            return;
        }

        // Top-three hand replacement effects (Tomorrow, Azami's Familiar and Underrealm Lich).
        Permanent lookChooseOneSource = findLookAtTopChooseOneToHandDrawReplacementSource(gameData, playerId);
        if (lookChooseOneSource != null) {
            resolveLookAtTopChooseOneToHandDrawReplacement(gameData, playerId, lookChooseOneSource);
            return;
        }

        // Enduring Renewal — "If you would draw a card, reveal the top card of your library instead.
        // If it's a creature card, put it into your graveyard. Otherwise, draw a card."
        Permanent enduringRenewalSource = findRevealTopCreatureToGraveyardElseDrawSource(gameData, playerId);
        if (enduringRenewalSource != null) {
            resolveRevealTopCreatureToGraveyardElseDraw(gameData, playerId, enduringRenewalSource);
            return;
        }

        Permanent counterDrawReplacementSource = findCounterDrawReplacementSource(
                gameData, playerId, CounterType.STUDY);
        if (counterDrawReplacementSource != null) {
            offerStudyCounterDrawReplacement(gameData, playerId, counterDrawReplacementSource);
            return;
        }

        // Uba Mask — "If a player would draw a card, that player exiles that card face up instead."
        // Global, mandatory: the exiled card carries an end-of-turn play permission for that player.
        Permanent ubaMaskSource = findUbaMaskSource(gameData);
        if (ubaMaskSource != null) {
            resolveUbaMaskDrawReplacement(gameData, playerId, ubaMaskSource);
            return;
        }

        // Notion Thief, Hullbreacher: an opponent of the source's controller who would draw a card except the first
        // one in each of their draw steps doesn't; the controller draws a card or creates a Treasure instead.
        if (!firstDrawStepDraw) {
            Set<UUID> appliedExtraDrawRedirects = extraDrawRedirectsApplied(gameData, playerId);
            List<ExtraDrawRedirect> redirects = extraDrawRedirects(gameData, playerId, appliedExtraDrawRedirects);
            if (!redirects.isEmpty()) {
                applyExtraDrawRedirect(gameData, playerId, appliedExtraDrawRedirects, redirects.getFirst());
                return;
            }
        }

        if (!firstDrawStepDraw) {
            FirstNonDrawStepDrawReplacement replacement =
                    findFirstNonDrawStepDrawReplacement(gameData, playerId);
            if (replacement != null) {
                applyFirstNonDrawStepDrawReplacement(gameData, playerId, replacement);
                return;
            }
        }

        FloatingContinuousEffect drawRedirect = applicableDrawRedirect(gameData, playerId);
        if (drawRedirect != null) {
            applyDrawRedirect(gameData, playerId, drawRedirect.controllerId());
            return;
        }

        // Blood Scrivener: if you would draw a card while you have no cards in hand, instead you
        // draw two cards and you lose 1 life. The hand is checked as the draw would happen, so only
        // the first draw of a multi-card draw sees an empty hand.
        if (performEmptyHandReplacementDraw(gameData, playerId)) {
            return;
        }

        // Thought Reflection / Alhammarret's Archive: if you would draw a card, draw two cards
        // instead, except for the first card drawn during the controller's own draw step.
        Permanent doubler = findDrawDoublerSource(gameData, playerId, firstDrawStepDraw);
        if (doubler != null) {
            applyDrawDoubling(gameData, playerId, doubler);
            return;
        }

        DrawFromBottomOfLibraryEffect.From from = drawPosition(gameData, playerId);
        if (from == DrawFromBottomOfLibraryEffect.From.ANY_POSITION) {
            List<Card> deck = gameData.playerDecks.get(playerId);
            if (deck != null && !deck.isEmpty()) {
                interactionHandlerRegistry.begin(gameData,
                        new PendingInteraction.DrawFromLibraryPositionChoice(playerId, deck.size()));
                return;
            }
        }

        // No replacement effect changed this draw unless it is one a replacement made instead of another (CR 614.6),
        // other than the one whose payload's instruction asked for it.
        boolean unreplaced = gameData.drawEventDepth == 1
                && gameData.drawReplacementsAppliedToCurrentDraw.getOrDefault(playerId, Set.of())
                        .equals(replacementsAppliedByResolvingPayload(gameData));
        performDrawCard(gameData, playerId, from != null, unreplaced);
    }

    /**
     * Makes {@code controllerId} draw instead of {@code playerId} (Plagiarize). The replacement draw is
     * itself a draw, so the new drawer's other replacement effects apply to it, but this redirect never
     * applies again to the same draw (CR 614.5).
     */
    private void redirectDraw(GameData gameData, UUID playerId, UUID controllerId) {
        boolean outermost = gameData.drawRedirectsAppliedToCurrentDraw.isEmpty();
        gameData.drawRedirectsAppliedToCurrentDraw.add(playerId);
        try {
            Set<UUID> applied = gameData.drawReplacementsAppliedToCurrentDraw.getOrDefault(playerId, Set.of());
            drawAsModifiedEvent(gameData, () -> resolveDrawCards(gameData, controllerId, 1, applied));
        } finally {
            if (outermost) {
                gameData.drawRedirectsAppliedToCurrentDraw.clear();
            }
        }
    }

    /**
     * The Plagiarize-style redirect of {@code playerId}'s draws that would apply to their draw now (the newest one when
     * several apply), or {@code null} when none does or one already applied to it (CR 614.5).
     */
    private FloatingContinuousEffect applicableDrawRedirect(GameData gameData, UUID playerId) {
        if (gameData.drawRedirectsAppliedToCurrentDraw.contains(playerId)) {
            return null;
        }
        List<FloatingContinuousEffect> redirects = gameData.floatingEffectsOnPlayer(playerId, RedirectDrawsEffect.class);
        return redirects.isEmpty() ? null : redirects.getLast();
    }

    private void applyDrawRedirect(GameData gameData, UUID playerId, UUID controllerId) {
        String playerName = gameData.playerIdToName.get(playerId);
        String controllerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.text(
                playerName + "'s draw is redirected — " + controllerName + " draws a card instead."));
        log.info("Game {} - Draw redirect: {}'s draw goes to {} instead", gameData.id, playerName, controllerName);
        redirectDraw(gameData, playerId, controllerId);
    }

    /**
     * Asks {@code playerId} which replacement applies to their draw when two or more would modify it (CR 616.1,
     * 616.1e), returning whether it asked. Once the chosen one has applied, the draw it made instead, if any, goes
     * through the ones that still apply to it (CR 616.1f). Each card that could dredge is an option of its own
     * (CR 702.52a); when only dredge applies, the player picks the card to dredge or declines, since dredge is optional.
     */
    private boolean beginDrawReplacementChoiceIfSeveralApply(GameData gameData, UUID playerId,
                                                            boolean firstDrawStepDraw) {
        Map<String, DrawOption> options = collectDrawReplacementOptions(gameData, playerId, firstDrawStepDraw);
        List<Card> dredgeCards = dredgeCards(gameData, playerId);
        if (options.isEmpty() && !dredgeCards.isEmpty()) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            List<Integer> dredgeIndices = dredgeCards.stream().map(graveyard::indexOf).toList();
            interactionHandlerRegistry.begin(gameData, PendingInteraction.GraveyardChoice
                    .builder(playerId, dredgeIndices, GraveyardChoiceDestination.DREDGE,
                            "Choose a card to dredge, or decline.")
                    .build());
            return true;
        }
        for (Card card : dredgeCards) {
            putUnique(options, GameText.builder().text("Dredge " + dredgeSupport.dredgeCount(gameData, card) + " \u2014 ")
                    .ref(GameText.ObjectRef.visible(card)).build(), card.getId());
        }
        if (options.size() < 2) {
            return false;
        }
        beginDrawReplacementSourceChoice(gameData, playerId, options, null);
        return true;
    }

    /**
     * The cards in {@code playerId}'s graveyard whose dredge could replace their draw now (CR 702.52a), less those
     * declined for it.
     */
    private List<Card> dredgeCards(GameData gameData, UUID playerId) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        return dredgeSupport.eligibleGraveyardIndices(gameData, playerId).stream()
                .map(graveyard::get)
                .filter(card -> !drawReplacementDeclined(gameData, playerId, card))
                .toList();
    }

    /**
     * Every replacement effect that would modify {@code playerId}'s draw now, keyed by the option the drawing player
     * picks among them (CR 616.1) and answered by {@link #resolveChosenDrawReplacementSource}. With an empty library a
     * win-instead replacement (Laboratory Maniac) is one only when another applies too: alone it applies as the card is
     * drawn. A draw doubler isn't one beside a first-non-draw-step replacement, whose draws it multiplies.
     */
    private Map<String, DrawOption> collectDrawReplacementOptions(GameData gameData, UUID playerId,
                                                                  boolean firstDrawStepDraw) {
        Map<String, DrawOption> others = new LinkedHashMap<>();
        Permanent emptyLibrarySource = emptyLibraryDrawReplacementSource(gameData, playerId);
        if (emptyLibrarySource != null) {
            putSourceOption(others, emptyLibrarySource);
        }
        Permanent revealCreaturesSource = findRevealCreaturesDrawReplacementSource(gameData, playerId);
        if (revealCreaturesSource != null) {
            putSourceOption(others, revealCreaturesSource);
        }
        Permanent ubaMaskSource = findUbaMaskSource(gameData);
        if (ubaMaskSource != null) {
            putSourceOption(others, ubaMaskSource);
        }
        Permanent lookAtTopSource = findLookAtTopChooseOneToHandDrawReplacementSource(gameData, playerId);
        if (lookAtTopSource != null) {
            putSourceOption(others, lookAtTopSource);
        }
        collectNextDrawReplacementOptions(gameData, playerId).forEach(others::putIfAbsent);
        collectStaticDrawReplacementOptions(gameData, playerId).forEach(others::putIfAbsent);
        FirstNonDrawStepDrawReplacement firstNonDrawStep = firstDrawStepDraw ? null
                : findFirstNonDrawStepDrawReplacement(gameData, playerId);
        Permanent drawDoublerSource = firstNonDrawStep != null
                ? null : findDrawDoublerSource(gameData, playerId, firstDrawStepDraw);
        if (drawDoublerSource != null) {
            putSourceOption(others, drawDoublerSource);
        }
        Permanent enduringRenewalSource = findRevealTopCreatureToGraveyardElseDrawSource(gameData, playerId);
        if (enduringRenewalSource != null) {
            putSourceOption(others, enduringRenewalSource);
        }
        Permanent studyCounterSource = findCounterDrawReplacementSource(gameData, playerId, CounterType.STUDY);
        if (studyCounterSource != null) {
            putSourceOption(others, studyCounterSource);
        }
        Permanent returnFromGraveyardSource = findReturnFromGraveyardInsteadOfDrawSource(gameData, playerId);
        if (returnFromGraveyardSource != null) {
            putSourceOption(others, returnFromGraveyardSource);
        }
        if (!firstDrawStepDraw) {
            for (ExtraDrawRedirect redirect : extraDrawRedirects(gameData, playerId,
                    extraDrawRedirectsApplied(gameData, playerId))) {
                putUnique(others, GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, redirect.source()))
                        .text(" (" + gameData.playerIdToName.get(redirect.controllerId()) + ")").build(),
                        redirect.source().getId());
            }
        }
        if (firstNonDrawStep != null) {
            putSourceOption(others, firstNonDrawStep.source());
        }
        FloatingContinuousEffect drawRedirect = applicableDrawRedirect(gameData, playerId);
        if (drawRedirect != null) {
            putUnique(others, GameText.plain(drawRedirect.sourceCardName()), drawRedirect.id());
        }
        List<Permanent> emptyHandSources = isHandEmpty(gameData, playerId)
                ? emptyHandDrawReplacementSources(gameData, playerId) : List.of();
        if (!emptyHandSources.isEmpty()) {
            putSourceOption(others, emptyHandSources.getFirst());
        }

        Map<String, DrawOption> options = new LinkedHashMap<>();
        Permanent skipSource = findDrawSkipSource(gameData, playerId);
        if (skipSource != null) {
            putSourceOption(options, skipSource);
        }
        collectExileReplacementSources(gameData, playerId, skipSource != null || !others.isEmpty())
                .forEach((name, source) -> options.putIfAbsent(name, DrawOption.plain(name, source.getId())));
        others.forEach(options::putIfAbsent);
        return options;
    }

    private List<UUID> opponentsInApnapOrder(GameData gameData, UUID controllerId) {
        List<UUID> opponents = new ArrayList<>();
        UUID activePlayerId = gameData.activePlayerId;
        if (activePlayerId != null && !activePlayerId.equals(controllerId)
                && gameData.playerIds.contains(activePlayerId)) {
            opponents.add(activePlayerId);
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(controllerId) && !playerId.equals(activePlayerId)
                    && gameData.playerIds.contains(playerId)) {
                opponents.add(playerId);
            }
        }
        return opponents;
    }

    /**
     * The player who draws instead of {@code playerId} under a Plagiarize-style redirect (the newest one when several
     * apply), or {@code null} when none does.
     */
    private UUID drawRedirectController(GameData gameData, UUID playerId) {
        List<FloatingContinuousEffect> redirects = gameData.floatingEffectsOnPlayer(playerId, RedirectDrawsEffect.class);
        return redirects.isEmpty() ? null : redirects.getLast().controllerId();
    }

    /**
     * The "the next time you would draw a card this turn" replacement effects of {@code type} that apply to
     * {@code playerId}'s draws, oldest first. Each is one floating effect on the drawing player that ends at cleanup or
     * as it replaces a draw (CR 614.1a).
     */
    private List<FloatingContinuousEffect> nextDrawReplacements(GameData gameData, UUID playerId,
                                                                Class<? extends CardEffect> type) {
        return gameData.floatingEffectsOnPlayer(playerId, type);
    }

    /**
     * Applies the oldest "next time you would draw" replacement of {@code type} on {@code playerId}: it has done its
     * work, so it ends. Returns its payload, or {@code null} when there is none.
     */
    private <T extends CardEffect> T useNextDrawReplacement(GameData gameData, UUID playerId, Class<T> type) {
        List<FloatingContinuousEffect> replacements = nextDrawReplacements(gameData, playerId, type);
        if (replacements.isEmpty()) {
            return null;
        }
        gameData.endFloatingEffect(replacements.getFirst());
        return type.cast(replacements.getFirst().effect());
    }

    public void resolveDrawCardWithoutStaticReplacementCheck(GameData gameData, UUID playerId) {
        if (preventDrawIfNeeded(gameData, playerId)) {
            return;
        }

        if (isDrawSkipped(gameData, playerId)) {
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(gameData, GameLog.text(playerName + " skips that draw."));
            log.info("Game {} - {} skips a draw (draw replacement in effect)", gameData.id, playerName);
            return;
        }

        UUID replacementController = drawRedirectController(gameData, playerId);
        if (replacementController != null && !gameData.drawRedirectsAppliedToCurrentDraw.contains(playerId)) {
            String playerName = gameData.playerIdToName.get(playerId);
            String controllerName = gameData.playerIdToName.get(replacementController);
            String logEntry = playerName + "'s draw is redirected — " + controllerName + " draws a card instead.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - Draw redirect: {}'s draw goes to {} instead",
                    gameData.id, playerName, controllerName);

            if (replacementController.equals(playerId)) {
                performDrawCard(gameData, replacementController);
            } else {
                redirectDraw(gameData, playerId, replacementController);
            }
            return;
        }

        performDrawCard(gameData, playerId);
    }

    /**
     * The card whose cycling ability's draw instruction {@code playerId}'s draw is part of ("if a cycling ability of
     * [a card] would cause you to draw a card"): the card of the resolving entry, or of the one waiting for an answer
     * mid-resolution, when that entry is a cycling ability {@code playerId} controls (CR 702.29a); else {@code null}.
     * A draw a replacement's payload makes is its own entry's, so no cycling ability's.
     */
    private static Card cycledCardCausingDraw(GameData gameData, UUID playerId) {
        StackEntry entry = gameData.resolvingEntry != null ? gameData.resolvingEntry
                : gameData.pendingEffectResolutionEntry;
        if (entry == null || !entry.isCyclingAbility() || !playerId.equals(entry.getControllerId())) {
            return null;
        }
        return entry.getCard();
    }

    private boolean preventDrawIfNeeded(GameData gameData, UUID playerId) {
        if (!isDrawPrevented(gameData, playerId)) {
            return false;
        }

        String playerName = gameData.playerIdToName.get(playerId);
        gameLogService.append(gameData, GameLog.text(playerName + " can't draw a card."));
        log.info("Game {} - {} can't draw (draw prevention in effect)", gameData.id, playerName);
        return true;
    }

    public boolean isDrawPrevented(GameData gameData, UUID playerId) {
        return isDrawPrevented(gameData, playerId, 0);
    }

    /**
     * Whether a draw restriction stops the player from drawing one more card once the {@code committedDraws} draws an
     * effect has already chosen for them, but not yet made, are counted as drawn this turn. A choice that would add a
     * draw past a "can't draw more than one card each turn" limit is then impossible and can't be chosen (CR 608.2d,
     * 121.3).
     */
    public boolean isDrawPrevented(GameData gameData, UUID playerId, int committedDraws) {
        int cardsDrawnThisTurn = LibraryHistory.cardsDrawn(gameData.turnHistory(), playerId) + committedDraws;
        return gameQueryService.activeStaticEffects(gameData, DrawRestrictionEffect.class).stream()
                .anyMatch(active -> active.effect().appliesTo(active.controllerId(), playerId)
                        && active.effect().preventsDraw(cardsDrawnThisTurn));
    }

    /**
     * The mandatory exile-style replacements that currently compete for this player's draw, keyed by card name: with
     * an empty library, a win-instead replacement (Laboratory Maniac) too when one of them, or another replacement
     * ({@code othersApply}: a static or next-draw one), also applies, so the drawing player chooses (CR 616.1).
     */
    private Map<String, Permanent> collectExileReplacementSources(GameData gameData, UUID playerId,
                                                                  boolean othersApply) {
        Map<String, Permanent> exileReplacementSources = new LinkedHashMap<>();
        Permanent exileTopCardsSource = findExileTopCardsMayPlayThisTurnDrawReplacementSource(gameData, playerId);
        if (exileTopCardsSource != null) {
            exileReplacementSources.putIfAbsent(exileTopCardsSource.getCard().getName(), exileTopCardsSource);
        }
        Permanent exileTopCardSource = findExileTopCardFaceDownInsteadOfDrawSource(gameData, playerId);
        if (exileTopCardSource != null) {
            exileReplacementSources.putIfAbsent(exileTopCardSource.getCard().getName(), exileTopCardSource);
        }
        if (!exileReplacementSources.isEmpty() || othersApply) {
            List<Card> libraryBeforeDraw = gameData.playerDecks.get(playerId);
            Permanent winOnEmptyLibrarySource = libraryBeforeDraw == null || libraryBeforeDraw.isEmpty()
                    ? findWinOnEmptyLibraryDrawSource(gameData, playerId) : null;
            if (winOnEmptyLibrarySource != null) {
                exileReplacementSources.putIfAbsent(
                        winOnEmptyLibrarySource.getCard().getName(), winOnEmptyLibrarySource);
            }
        }
        return exileReplacementSources;
    }

    /**
     * The first permanent whose active {@link SkipDrawsEffect} names {@code playerId} ("that player skips that draw
     * instead"), in turn order: none of a face-down or ability-less permanent's (CR 708.2a, 613.1f), a conditional
     * one ("while your library has no cards in it") only while its condition holds.
     */
    private Permanent findDrawSkipSource(GameData gameData, UUID playerId) {
        for (var active : gameQueryService.activeStaticEffects(gameData, SkipDrawsEffect.class)) {
            if (SubjectResolutionService.namesPlayer(gameData, active.source(), active.controllerId(), playerId,
                    active.effect().players())) {
                return active.source();
            }
        }
        return null;
    }

    private void skipDraw(GameData gameData, UUID playerId) {
        String playerName = gameData.playerIdToName.get(playerId);
        gameLogService.append(gameData, GameLog.text(playerName + " skips that draw."));
        log.info("Game {} - {} skips a draw (draw replacement in effect)", gameData.id, playerName);
    }

    private boolean isDrawSkipped(GameData gameData, UUID playerId) {
        return findDrawSkipSource(gameData, playerId) != null;
    }

    private Permanent findExileTopCardFaceDownInsteadOfDrawSource(GameData gameData, UUID playerId) {
        List<GameQueryService.ActiveStaticEffect<ExileTopCardFaceDownInsteadOfDrawReplacement>> sources =
                gameQueryService.activeStaticEffects(gameData, playerId, ExileTopCardFaceDownInsteadOfDrawReplacement.class);
        return sources.isEmpty() ? null : sources.getFirst().source();
    }

    /**
     * Where {@code playerId}'s permanents make them draw from ({@link DrawFromBottomOfLibraryEffect}), or {@code null}
     * for the top: a choice of any position when one lets them draw from anywhere (it includes the bottom), else the
     * bottom. Only active static abilities count: none of a face-down permanent or one that lost its abilities.
     */
    private DrawFromBottomOfLibraryEffect.From drawPosition(GameData gameData, UUID playerId) {
        DrawFromBottomOfLibraryEffect.From from = null;
        for (var active : gameQueryService.activeStaticEffects(gameData, playerId, DrawFromBottomOfLibraryEffect.class)) {
            if (active.effect().from() == DrawFromBottomOfLibraryEffect.From.ANY_POSITION) {
                return DrawFromBottomOfLibraryEffect.From.ANY_POSITION;
            }
            from = active.effect().from();
        }
        return from;
    }

    /** Replaces the controller's draw with a face-down exile tracked with the source permanent. */
    private void resolveExileTopCardFaceDownInsteadOfDraw(
            GameData gameData, UUID playerId, Permanent source) {
        List<Card> deck = gameData.playerDecks.get(playerId);
        String playerName = gameData.playerIdToName.get(playerId);

        if (deck == null || deck.isEmpty()) {
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + "'s draw is replaced; ", source.getCard(), " exiles nothing."));
            return;
        }

        Card exiled = deck.removeFirst();
        exileService.exileCardFaceDown(gameData, playerId, exiled, source.getId());

        gameLogService.append(gameData, GameLog.builder()
                .text(playerName + " exiles a card face down with ")
                .card(source.getCard())
                .text(" instead of drawing.")
                .build());
        log.info("Game {} - {} exiles the top card of their library face down with {} instead of drawing",
                gameData.id, playerName, source.getCard().getName());
    }

    private Permanent findUbaMaskSource(GameData gameData) {
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                boolean hasEffect = gameQueryService.hasActiveStaticEffect(
                        gameData, permanent, UbaMaskDrawReplacementEffect.class);
                if (hasEffect) {
                    return permanent;
                }
            }
        }
        return null;
    }

    /**
     * Uba Mask replacement: the card that would have been drawn is exiled face up instead, tracked
     * against Uba Mask, and the player who would have drawn it may play it this turn (normal timing
     * and costs). An empty library exiles nothing and does not lose the game — the draw was replaced.
     */
    private void resolveUbaMaskDrawReplacement(GameData gameData, UUID playerId, Permanent source) {
        List<Card> deck = gameData.playerDecks.get(playerId);
        String playerName = gameData.playerIdToName.get(playerId);

        if (deck == null || deck.isEmpty()) {
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + "'s library is empty; ", source.getCard(), " exiles nothing."));
            return;
        }

        Card exiled = deck.removeFirst();
        exileService.exileCard(gameData, playerId, exiled, source.getId());
        gameData.grantExilePlayPermission(exiled.getId(),
                new ExilePlayPermissionEffect(playerId).withStaticSourcePermanentId(source.getId()),
                null, playerId, Duration.UNTIL_END_OF_TURN);

        gameLogService.append(gameData, GameLog.builder()
                .text(playerName + " exiles ").card(exiled)
                .text(" face up with ").card(source.getCard())
                .text(" instead of drawing (may play it this turn).").build());
        log.info("Game {} - {} exiles {} face up with Uba Mask instead of drawing",
                gameData.id, playerName, exiled.getName());
    }

    private boolean isHandEmpty(GameData gameData, UUID playerId) {
        List<Card> hand = gameData.playerHands.get(playerId);
        return hand == null || hand.isEmpty();
    }

    public boolean hasQuantumRiddlerDrawReplacement(GameData gameData, UUID playerId) {
        return !findQuantumRiddlerDrawReplacementSources(gameData, playerId, Set.of()).isEmpty();
    }

    /**
     * {@code playerId}'s Quantum Riddlers whose replacement is active and not among {@code applied} (CR 614.5), each
     * of which adds one card to the same draw instruction.
     */
    private List<Permanent> findQuantumRiddlerDrawReplacementSources(GameData gameData, UUID playerId,
                                                                     Set<UUID> applied) {
        List<Permanent> sources = new ArrayList<>();
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return sources;
        }

        for (Permanent permanent : battlefield) {
            if (applied.contains(permanent.getId()) || hasNoAbilities(gameData, permanent)) continue;
            boolean active = permanent.getCard().getStaticEffects().stream()
                    .anyMatch(effect -> isActiveQuantumRiddlerDrawReplacement(
                            gameData, permanent, playerId, effect));
            if (active) {
                sources.add(permanent);
            }
        }
        return sources;
    }

    private boolean isActiveQuantumRiddlerDrawReplacement(GameData gameData, Permanent permanent,
                                                          UUID controllerId, CardEffect effect) {
        if (effect.getClass() == QuantumRiddlerDrawReplacementEffect.class) {
            return true;
        }
        if (effect.getClass() != ConditionalEffect.class) {
            return false;
        }

        ConditionalEffect conditional = (ConditionalEffect) effect;
        return conditional.wrapped().getClass()
                == QuantumRiddlerDrawReplacementEffect.class
                && conditionEvaluationService.isMet(gameData, conditional.condition(),
                ConditionContext.forPermanent(permanent, controllerId));
    }

    /**
     * Blood Scrivener's "instead you draw two cards and you lose 1 life". The life loss is part of the modified draw,
     * so the Lich's Duel Mastery sacrifice that replaces it asks its CR 616.1 questions before anything of that draw
     * happens (CR 616.1f): the draw is then put back as the next draw of its instruction and waits like a draw paused
     * for a replacement choice, and once every answer is in it is drawn again, the sacrifice performing the answered
     * batch. The two draws are draws of the modified event, which the replacements not yet applied to it may still
     * modify (CR 616.1f), a second Scrivener's included while the hand is still empty; when they wait for a choice, the
     * life is lost after them.
     */
    private boolean performEmptyHandReplacementDraw(GameData gameData, UUID playerId) {
        if (!isHandEmpty(gameData, playerId)) {
            return false;
        }
        List<Permanent> sources = emptyHandDrawReplacementSources(gameData, playerId);
        if (sources.isEmpty()) {
            return false;
        }
        DepartureIntent sacrifice = gameQueryService.canPlayerLoseLife(gameData, playerId)
                ? lifeSupport.lifeLossSacrifice(gameData, playerId) : null;
        if (sacrifice != null
                && departureService.askBeforeEvent(gameData, DepartureBatch.of(List.of(sacrifice)))) {
            gameData.pendingCardDraws.addFirst(PendingCardDraw.single(playerId,
                    gameData.drawReplacementsAppliedToCurrentDraw.getOrDefault(playerId, Set.of())));
            return true;
        }
        Permanent scrivener = sources.getFirst();
        Set<UUID> applied = applyingToCurrentDraw(gameData, playerId, scrivener.getId());
        beforeWaitingDraws(gameData, () -> {
            resolveDrawCards(gameData, playerId, 2, applied);
            if (gameData.status == GameStatus.FINISHED) {
                return;
            }
            if (drawChoicePending(gameData)) {
                gameData.pendingCardDraws.addLast(
                        PendingCardDraw.lifeLoss(playerId, scrivener.getCard().getName()));
            } else {
                loseLifeForReplacedDraw(gameData, playerId, scrivener.getCard().getName());
            }
        });
        return true;
    }

    /** The "and you lose 1 life" of {@code source}'s replaced draw, after its draws. */
    private void loseLifeForReplacedDraw(GameData gameData, UUID playerId, String source) {
        DepartureIntent sacrifice = gameQueryService.canPlayerLoseLife(gameData, playerId)
                ? lifeSupport.lifeLossSacrifice(gameData, playerId) : null;
        lifeSupport.applyLifeLoss(gameData, playerId, 1, source);
        if (sacrifice != null) {
            DepartureService.discardAnsweredEventBatch(gameData, sacrifice);
        }
    }

    /** {@code playerId}'s permanents whose empty-hand draw replacement (Blood Scrivener) can still apply to their draw. */
    private List<Permanent> emptyHandDrawReplacementSources(GameData gameData, UUID playerId) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> !drawReplacementApplied(gameData, playerId, permanent)
                        && gameQueryService.hasActiveStaticEffect(
                        gameData, permanent, EmptyHandDrawExtraCardAndLoseLifeEffect.class))
                .toList();
    }

    /**
     * Records that {@code playerId} is taking a draw during their own draw step, returning whether
     * this is the first such draw this turn.
     */
    private boolean markFirstDrawStepDraw(GameData gameData, UUID playerId) {
        if (!playerId.equals(gameData.activePlayerId) || gameData.currentStep != TurnStep.DRAW) {
            return false;
        }
        return !gameData.drawStepFirstDrawTaken.contains(playerId);
    }

    /**
     * Whether {@code permanent} has none of its card's abilities: it is face down (CR 708.2a) or lost them (CR 613.1f).
     */
    private boolean hasNoAbilities(GameData gameData, Permanent permanent) {
        return permanent.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, permanent);
    }

    /** A replacement's source on the battlefield of one of the drawing player's opponents, with its controller. */
    private record OpponentSource(Card card, UUID controllerId, UUID sourcePermanentId) {
    }

    /** An opponent's {@link OpponentExtraDrawsRedirectedEffect} that would replace a draw, with its controller. */
    private record ExtraDrawRedirect(Permanent source, UUID controllerId,
                                     OpponentExtraDrawsRedirectedEffect.Payload payload) {
    }

    /**
     * The {@link OpponentExtraDrawsRedirectedEffect}s of {@code playerId}'s opponents that would replace their draw
     * (Notion Thief's draw, Hullbreacher's Treasure), their cards not among {@code appliedCardIds} (CR 614.5), in
     * APNAP order; of one controller's sources with the same payload only the first, since applying either does the
     * same. A face-down permanent has none of its card's abilities (CR 708.2a).
     */
    private List<ExtraDrawRedirect> extraDrawRedirects(GameData gameData, UUID playerId, Set<UUID> appliedCardIds) {
        List<ExtraDrawRedirect> redirects = new ArrayList<>();
        for (UUID opponentId : opponentsInApnapOrder(gameData, playerId)) {
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(opponentId, List.of())) {
                if (appliedCardIds.contains(permanent.getCard().getId()) || hasNoAbilities(gameData, permanent)) {
                    continue;
                }
                permanent.getCard().getStaticEffects().stream()
                        .filter(OpponentExtraDrawsRedirectedEffect.class::isInstance)
                        .map(effect -> ((OpponentExtraDrawsRedirectedEffect) effect).payload())
                        .distinct()
                        .filter(payload -> redirects.stream().noneMatch(redirect ->
                                redirect.controllerId().equals(opponentId) && redirect.payload() == payload))
                        .forEach(payload -> redirects.add(new ExtraDrawRedirect(permanent, opponentId, payload)));
            }
        }
        return redirects;
    }

    /**
     * The opponents' extra-draw replacements already applied to {@code playerId}'s draw (CR 614.5): the ones of the
     * draw a Notion Thief made them draw, remembered past a pause of that draw.
     */
    private Set<UUID> extraDrawRedirectsApplied(GameData gameData, UUID playerId) {
        Set<UUID> applied = new java.util.HashSet<>(gameData.extraDrawRedirectsAppliedToCurrentDraw);
        applied.addAll(gameData.pendingDrawExtraRedirectsApplied.getOrDefault(playerId, Set.of()));
        return Set.copyOf(applied);
    }

    /**
     * Applies an opponent's extra-draw replacement to {@code drawerId}'s draw: a Notion Thief makes its controller the
     * drawer, whose draw then goes through every replacement that applies to it, the extra-draw ones not yet applied
     * included (CR 614.5, 616.1f; Notion Thief's ruling); a Hullbreacher ends it with a Treasure.
     */
    private void applyExtraDrawRedirect(GameData gameData, UUID drawerId, Set<UUID> appliedCardIds,
                                        ExtraDrawRedirect redirect) {
        Set<UUID> applied = new java.util.HashSet<>(appliedCardIds);
        applied.add(redirect.source().getCard().getId());
        boolean firstApplied = appliedCardIds.isEmpty();
        String controllerName = gameData.playerIdToName.get(redirect.controllerId());
        gameLogService.append(gameData, GameLog.builder()
                .text(gameData.playerIdToName.get(drawerId) + (firstApplied ? " skips a draw — " : " skips the extra draw — "))
                .card(redirect.source().getCard())
                .text(redirect.payload() == OpponentExtraDrawsRedirectedEffect.Payload.CREATE_A_TREASURE
                        ? " makes " + controllerName + " create a Treasure token instead."
                        : " makes " + controllerName + " draw a card instead.")
                .build());
        if (redirect.payload() == OpponentExtraDrawsRedirectedEffect.Payload.CREATE_A_TREASURE) {
            permanentControlSupport.applyCreateToken(gameData, redirect.controllerId(), HULLBREACHER_TREASURE, 1,
                    redirect.source().getCard().getSetCode());
            return;
        }
        drawAsRedirectedExtraDraw(gameData, drawerId, redirect.controllerId(), applied);
    }

    /**
     * The draw a Notion Thief made {@code drawerId} draw instead: a draw of theirs, so their own replacement effects
     * apply to it (Thought Reflection, Abundance, dredge), and of the extra-draw ones only those not yet applied to it
     * (CR 614.5, 616.1f). What already applied to {@code replacedDrawerId}'s draw doesn't apply to it either.
     */
    private void drawAsRedirectedExtraDraw(GameData gameData, UUID replacedDrawerId, UUID drawerId,
                                           Set<UUID> appliedCardIds) {
        boolean outermost = gameData.extraDrawRedirectsAppliedToCurrentDraw.isEmpty();
        gameData.extraDrawRedirectsAppliedToCurrentDraw.addAll(appliedCardIds);
        // Remembered past a pause of this draw for an optional replacement, which resumes it without this call.
        gameData.pendingDrawExtraRedirectsApplied.put(drawerId, Set.copyOf(appliedCardIds));
        gameData.drawReplacementsAppliedToCurrentDraw.put(drawerId,
                gameData.drawReplacementsAppliedToCurrentDraw.getOrDefault(replacedDrawerId, Set.of()));
        gameData.declinedDrawReplacementSources.remove(drawerId);
        try {
            drawAsModifiedEvent(gameData, () -> resolveCurrentDrawCard(gameData, drawerId, false));
        } finally {
            if (outermost) {
                gameData.extraDrawRedirectsAppliedToCurrentDraw.clear();
            }
        }
    }

    /**
     * The permanents of {@code playerId}'s opponents whose {@link OpponentDrawTwoOrMoreReplacedEffect} replaces
     * {@code playerId}'s draw of two or more cards (Alms Collector), in APNAP order, one for each controller: two
     * controllers' replacements make different players draw, so the drawer chooses between them (Alms Collector's
     * ruling, CR 616.1). Those among {@code applied} don't apply again (CR 614.5), and a face-down permanent has none
     * of its card's abilities (CR 708.2a).
     */
    private List<OpponentSource> opponentDrawTwoOrMoreReplacementSources(GameData gameData, UUID playerId,
                                                                         Set<UUID> applied) {
        List<OpponentSource> sources = new ArrayList<>();
        for (UUID opponentId : opponentsInApnapOrder(gameData, playerId)) {
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(opponentId, List.of())) {
                if (applied.contains(permanent.getId()) || hasNoAbilities(gameData, permanent)) continue;
                boolean hasEffect = permanent.getCard().getStaticEffects().stream()
                        .anyMatch(effect -> effect instanceof OpponentDrawTwoOrMoreReplacedEffect);
                if (hasEffect) {
                    sources.add(new OpponentSource(permanent.getCard(), opponentId, permanent.getId()));
                    break;
                }
            }
        }
        return sources;
    }

    private void resolveOpponentDrawTwoOrMoreReplacement(GameData gameData, UUID playerId,
                                                          Set<UUID> appliedReplacements,
                                                          OpponentSource almsCollector) {
        Card source = almsCollector.card();
        UUID sourceControllerId = almsCollector.controllerId();
        String playerName = gameData.playerIdToName.get(playerId);
        String controllerName = gameData.playerIdToName.get(sourceControllerId);
        gameLogService.append(gameData, GameLog.builder()
                .text(playerName + "'s multi-card draw is replaced by ")
                .card(source)
                .text("; " + playerName + " and " + controllerName + " each draw a card.")
                .build());

        UUID firstPlayerId = sourceControllerId.equals(gameData.activePlayerId) ? sourceControllerId : playerId;
        UUID secondPlayerId = firstPlayerId.equals(playerId) ? sourceControllerId : playerId;
        Set<UUID> applied = applying(appliedReplacements, almsCollector.sourcePermanentId());
        // The two draws are the modified event, so neither is a draw the instruction asked for.
        drawAsModifiedEvent(gameData, () -> {
            resolveDrawCards(gameData, firstPlayerId, 1, applied);
            if (gameData.status != GameStatus.FINISHED) {
                resolveDrawCards(gameData, secondPlayerId, 1, applied);
            }
        });
    }

    /**
     * Performs {@code draws}, the draws a replacement effect made instead of a draw, as that modified event: none of
     * them is the draw the instruction asked for (CR 614.6). When a draw choice makes them wait, the event lasts until
     * the waiting draws are performed ({@link PendingCardDraw#endOfModifiedEvent}).
     */
    private void drawAsModifiedEvent(GameData gameData, Runnable draws) {
        beforeWaitingDraws(gameData, () -> performAsModifiedEvent(gameData, draws));
    }

    private void performAsModifiedEvent(GameData gameData, Runnable draws) {
        gameData.drawEventDepth++;
        boolean waiting = false;
        try {
            draws.run();
            waiting = gameData.status != GameStatus.FINISHED && drawChoicePending(gameData);
        } finally {
            if (waiting) {
                gameData.pendingCardDraws.addLast(PendingCardDraw.endOfModifiedEvent());
            } else {
                gameData.drawEventDepth--;
            }
        }
    }

    /**
     * Replaces {@code playerId}'s draw with {@code doubler}'s two (times Maro's Gone Nuts' factor), one modified
     * instruction the replacements not yet applied may still modify: an Alms Collector as a whole, another doubler
     * each of its draws (CR 614.5, 616.1f, 616.2).
     */
    private void applyDrawDoubling(GameData gameData, UUID playerId, Permanent doubler) {
        int drawCount = 2 * MaroGoneNutsSupport.doublingFactor(gameData);
        String playerName = gameData.playerIdToName.get(playerId);
        gameLogService.append(gameData, GameLog.text(playerName + "'s draw is doubled — they draw "
                + drawCount + " cards instead."));
        log.info("Game {} - {}'s draw doubled", gameData.id, playerName);
        resolveDrawCards(gameData, playerId, drawCount, applyingToCurrentDraw(gameData, playerId, doubler.getId()));
    }

    /**
     * A permanent whose draw-doubling replacement applies to this draw and didn't yet apply to the event it is part of
     * (CR 614.5), if any; an "except the first one you draw in each of your draw steps" one leaves that draw alone.
     */
    private Permanent findDrawDoublerSource(GameData gameData, UUID playerId, boolean firstDrawStepDraw) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return null;
        for (Permanent permanent : battlefield) {
            if (drawReplacementApplied(gameData, playerId, permanent) || hasNoAbilities(gameData, permanent)) continue;
            for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                if (isActiveDoubleDrawReplacement(gameData, permanent, playerId, effect, false)
                        || (!firstDrawStepDraw
                        && isActiveDoubleDrawReplacement(gameData, permanent, playerId, effect, true))) {
                    return permanent;
                }
            }
        }
        return null;
    }

    /**
     * Whether {@code effect} is a {@link DoubleDrawReplacementEffect} of the given kind (that leaves the first draw of
     * each draw step alone or not) that applies now: as it is, or wrapped in a {@link ConditionalEffect} whose condition
     * holds for its permanent.
     */
    private boolean isActiveDoubleDrawReplacement(GameData gameData, Permanent permanent,
                                                   UUID controllerId, CardEffect effect, boolean exceptFirst) {
        if (effect instanceof DoubleDrawReplacementEffect doubler) {
            return doubler.exceptFirstDrawStepDraw() == exceptFirst;
        }
        if (!(effect instanceof ConditionalEffect conditional)
                || !(conditional.wrapped() instanceof DoubleDrawReplacementEffect doubler)
                || doubler.exceptFirstDrawStepDraw() != exceptFirst) {
            return false;
        }
        return conditionEvaluationService.isMet(gameData, conditional.condition(),
                ConditionContext.forPermanent(permanent, controllerId));
    }

    private Permanent findCounterDrawReplacementSource(GameData gameData, UUID playerId,
                                                        CounterType counterType) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return null;
        }

        for (Permanent permanent : battlefield) {
            if (drawReplacementDeclined(gameData, playerId, permanent.getCard())) continue;
            boolean hasEffect = gameQueryService.hasActiveStaticEffect(gameData, permanent,
                    CounterDrawReplacementEffect.class, effect -> effect.counterType() == counterType);
            if (hasEffect) {
                return permanent;
            }
        }
        return null;
    }

    private FirstNonDrawStepDrawReplacement findFirstNonDrawStepDrawReplacement(
            GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return null;
        }

        for (Permanent permanent : battlefield) {
            if (gameData.firstNonDrawStepDrawReplacementsUsedThisTurn.contains(permanent.getId())) {
                continue;
            }
            if (hasNoAbilities(gameData, permanent)) {
                continue;
            }
            for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                if (effect instanceof FirstNonDrawStepDrawReplacementEffect replacement) {
                    return new FirstNonDrawStepDrawReplacement(permanent, replacement);
                }
            }
        }
        return null;
    }

    /**
     * Replaces {@code playerId}'s first draw this turn outside their draw step with its source's draws, one modified
     * instruction the other replacements may still modify (CR 616.1f), used up for the turn.
     */
    private void applyFirstNonDrawStepDrawReplacement(GameData gameData, UUID playerId,
                                                      FirstNonDrawStepDrawReplacement replacement) {
        gameData.firstNonDrawStepDrawReplacementsUsedThisTurn.add(replacement.source().getId());
        int drawCount = replacement.effect().replacementDrawCount();
        String playerName = gameData.playerIdToName.get(playerId);
        gameLogService.append(gameData, GameLog.builder()
                .text(playerName + " draws " + drawCount + " cards instead with ")
                .ref(FaceDownVisibility.ref(gameData, replacement.source())).text(".").build());
        resolveDrawCards(gameData, playerId, drawCount,
                applyingToCurrentDraw(gameData, playerId, replacement.source().getId()));
    }

    /** Offers {@code playerId} to put a study counter on {@code source} instead of drawing (Pursuit of Knowledge). */
    private void offerStudyCounterDrawReplacement(GameData gameData, UUID playerId, Permanent source) {
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                source.getCard(),
                playerId,
                List.of(new ReplaceSingleDrawEffect(playerId, DrawReplacementKind.STUDY_COUNTER)),
                GameText.builder()
                        .text("Put a study counter on ")
                        .ref(FaceDownVisibility.ref(gameData, source))
                        .text(" instead of drawing?")
                        .build(),
                null,
                null,
                source.getId()));
    }

    private record FirstNonDrawStepDrawReplacement(
            Permanent source,
            FirstNonDrawStepDrawReplacementEffect effect) {
    }

    private Permanent findReturnFromGraveyardInsteadOfDrawSource(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return null;
        }

        for (Permanent permanent : battlefield) {
            boolean hasEffect = gameQueryService.hasActiveStaticEffect(
                    gameData, permanent, ReturnFromGraveyardInsteadOfDrawEffect.class);
            if (hasEffect) {
                return permanent;
            }
        }
        return null;
    }

    /**
     * Forbidden Crypt's "If you would draw a card, return a card from your graveyard to your hand instead. If you
     * can't, you lose the game." for {@code playerId}'s draw.
     */
    private void resolveReturnFromGraveyardInsteadOfDraw(GameData gameData, UUID playerId) {
        // A prior forced return from the same multi-card draw is still awaiting a choice; don't
        // stack another interaction over it (it would overwrite the active one).
        if (gameData.interaction.isAwaitingInput()) {
            return;
        }
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null || graveyard.isEmpty()) {
            // Can't return a card — the player loses the game (CR 104.3e, replacement wording).
            if (gameOutcomeService.resolveLoss(gameData, playerId, LossReason.EFFECT) == LossOutcome.LOSES) {
                UUID winnerId = gameQueryService.getOpponentId(gameData, playerId);
                String lossLog = gameData.playerIdToName.get(playerId)
                        + " can't return a card from their graveyard and loses the game.";
                gameLogService.append(gameData, GameLog.text(lossLog));
                log.info("Game {} - {} loses (Forbidden Crypt: empty graveyard on draw)",
                        gameData.id, gameData.playerIdToName.get(playerId));
                gameOutcomeService.declareWinner(gameData, winnerId);
            }
            return;
        }
        List<Integer> validIndices = IntStream.range(0, graveyard.size()).boxed().toList();
        interactionHandlerRegistry.begin(gameData, PendingInteraction.GraveyardChoice
                .builder(playerId, validIndices, GraveyardChoiceDestination.HAND,
                        "Return a card from your graveyard to your hand.")
                .mandatory(true)
                .build());
    }

    /**
     * Resolves replacements whose condition is specifically an empty-library draw. These must be
     * checked before {@link #performDrawCard} applies the normal empty-library loss.
     */
    private boolean resolveEmptyLibraryDrawReplacement(GameData gameData, UUID playerId) {
        Permanent source = emptyLibraryDrawReplacementSource(gameData, playerId);
        if (source == null) {
            return false;
        }

        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        List<Integer> creatureIndices = graveyard == null
                ? List.of()
                : IntStream.range(0, graveyard.size())
                        .filter(index -> gameQueryService.cardHasType(graveyard.get(index), CardType.CREATURE, gameData))
                        .filter(index -> !gameQueryService.isCardBlockedFromEnteringFromZone(
                                gameData, graveyard.get(index), Zone.GRAVEYARD))
                        .boxed()
                        .toList();
        if (creatureIndices.isEmpty()) {
            if (gameOutcomeService.resolveLoss(gameData, playerId, LossReason.EFFECT) == LossOutcome.LOSES) {
                UUID winnerId = gameQueryService.getOpponentId(gameData, playerId);
                String lossLog = gameData.playerIdToName.get(playerId)
                        + " can't return a creature card from their graveyard and loses the game.";
                gameLogService.append(gameData, GameLog.text(lossLog));
                log.info("Game {} - {} loses ({}: no creature in graveyard on empty-library draw)",
                        gameData.id, gameData.playerIdToName.get(playerId), source.getCard().getName());
                gameOutcomeService.declareWinner(gameData, winnerId);
            }
            return true;
        }

        interactionHandlerRegistry.begin(gameData, PendingInteraction.GraveyardChoice
                .builder(playerId, creatureIndices, GraveyardChoiceDestination.BATTLEFIELD,
                        "Return a creature card from your graveyard to the battlefield.")
                .mandatory(true)
                .build());
        return true;
    }

    /**
     * The permanent whose {@link EmptyLibraryDrawReplacementEffect} replaces {@code playerId}'s draw now: only while
     * their library is empty.
     */
    private Permanent emptyLibraryDrawReplacementSource(GameData gameData, UUID playerId) {
        List<Card> library = gameData.playerDecks.get(playerId);
        if (library != null && !library.isEmpty()) {
            return null;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return null;
        }

        for (Permanent permanent : battlefield) {
            if (hasNoAbilities(gameData, permanent)) {
                continue;
            }
            boolean hasEffect = permanent.getCard().getStaticEffects().stream()
                    .anyMatch(EmptyLibraryDrawReplacementEffect.class::isInstance);
            if (hasEffect) {
                return permanent;
            }
        }
        return null;
    }

    /**
     * The pending "the next time you would draw a card this turn, [effects] instead" replacements ({@link
     * RegisterNextDrawReplacementEffect}) on {@code playerId}, oldest first, keyed by the option the drawing player
     * picks among them (CR 616.1): its source's name, its X when it has one, and its target's when it has one.
     * Replacements that would do the same (from the same source permanent, with the same X and target) are one option;
     * the key's value is the oldest one's floating-effect id.
     */
    private Map<String, DrawOption> collectNextDrawReplacementOptions(GameData gameData, UUID playerId) {
        Map<String, DrawOption> options = new LinkedHashMap<>();
        Set<List<Object>> seen = new java.util.HashSet<>();
        for (FloatingContinuousEffect pending : gameData.floatingEffectsOnPlayer(playerId,
                RegisterNextDrawReplacementEffect.class)) {
            var replacement = (RegisterNextDrawReplacementEffect) pending.effect();
            if (!seen.add(java.util.Arrays.asList(pending.sourceCardName(), pending.controllerId(),
                    pending.sourcePermanentId(), replacement.effects(), replacement.targetId(), replacement.xValue()))) {
                continue;
            }
            GameText.Builder label = GameText.builder().text(pending.sourceCardName());
            if (replacement.xValue() > 0) {
                label.text(" (X=" + replacement.xValue() + ")");
            }
            if (replacement.targetId() != null) {
                Permanent targetPermanent = gameQueryService.findPermanentById(gameData, replacement.targetId());
                label.text(" \u2014 ");
                if (targetPermanent != null) {
                    label.ref(FaceDownVisibility.ref(gameData, targetPermanent));
                } else {
                    label.text(gameData.playerIdToName.getOrDefault(replacement.targetId(), "target"));
                }
            }
            putUnique(options, label.build(), pending.id());
        }
        return options;
    }

    /**
     * Applies the pending next-draw replacement whose floating effect is {@code floatingId} to {@code playerId}'s draw:
     * it has done its work, so it ends, and its effects happen instead of the draw (CR 614.6), as an entry of their own
     * that uses no stack, inside whatever resolution is under way. Returns whether one was applied.
     */
    private boolean applyNextDrawReplacement(GameData gameData, UUID playerId, UUID floatingId) {
        FloatingContinuousEffect replacement = gameData.floatingEffectsOnPlayer(playerId,
                        RegisterNextDrawReplacementEffect.class).stream()
                .filter(floating -> floating.id().equals(floatingId))
                .findFirst().orElse(null);
        if (replacement == null) {
            return false;
        }
        gameData.endFloatingEffect(replacement);
        var payload = (RegisterNextDrawReplacementEffect) replacement.effect();
        resolveDrawReplacementEffects(gameData, playerId, payload.sourceCard(), replacement.controllerId(),
                replacement.sourcePermanentId(), payload.effects(), payload.targetId(), payload.xValue());
        return true;
    }

    /**
     * Resolves a draw replacement's {@code effects} in place of {@code playerId}'s draw (CR 614.6): as an entry of their
     * own that uses no stack, inside whatever resolution is under way, the drawing player as its triggering player.
     * No effects skip the draw. A draw the effects make is a draw of the modified event: the entry carries the cards
     * whose replacements already applied to the replaced draw or were declined for it, {@code source} included, and
     * none of them applies to that draw again (CR 614.5). A replaced draw a cycling ability causes has the cycled card
     * as the entry's triggering card ("the cycled card", {@code Subjects.triggeringCards()}).
     */
    private void resolveDrawReplacementEffects(GameData gameData, UUID playerId, Card source, UUID controllerId,
                                               UUID sourcePermanentId, List<CardEffect> effects, UUID targetId,
                                               int xValue) {
        String playerName = gameData.playerIdToName.get(playerId);
        if (effects.isEmpty()) {
            gameLogService.append(gameData, GameLog.builder()
                    .text(playerName + " skips that draw with ").card(source).text(".")
                    .build());
            log.info("Game {} - {} skips a draw with {}", gameData.id, playerName, source.getName());
            return;
        }
        gameLogService.append(gameData, GameLog.builder()
                .text(playerName + "'s draw is replaced by ").card(source).text(".")
                .build());
        log.info("Game {} - {}'s draw is replaced by {}", gameData.id, playerName, source.getName());
        StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source, controllerId,
                source.getName() + "'s draw replacement", new ArrayList<>(effects), targetId, sourcePermanentId);
        entry.setTriggeringPlayerId(playerId);
        Card cycled = cycledCardCausingDraw(gameData, playerId);
        if (cycled != null) {
            entry.setTriggeringCards(List.of(cycled));
        }
        entry.setXValue(xValue);
        entry.setDrawReplacement(true);
        Set<UUID> applied = new java.util.HashSet<>(
                gameData.drawReplacementsAppliedToCurrentDraw.getOrDefault(playerId, Set.of()));
        applied.addAll(gameData.declinedDrawReplacementSources.getOrDefault(playerId, Set.of()));
        applied.add(source.getId());
        entry.setDrawReplacementsApplied(Set.copyOf(applied));
        // The payload's instructions are instructions of their own: a draw one of them asks for is that instruction's
        // draw (its "that card", CR 121.6c) unless a further replacement changes it, so it is performed one event deep.
        int replacedEventDepth = gameData.drawEventDepth;
        gameData.drawEventDepth = 0;
        try {
            effectResolutionService.resolveNestedInCurrentResolution(gameData, entry);
        } finally {
            gameData.drawEventDepth += replacedEventDepth;
        }
    }

    /**
     * The static "if [a player] would draw a card, [you may] [effects] instead" replacements ({@link
     * DrawReplacementEffect}) that apply to {@code playerId}'s draw now, keyed by the option the drawing player picks
     * among them (CR 616.1): its source's name. One already declined for this draw doesn't apply again (CR 614.5), and an
     * optional one whose effects search a library its controller may not search isn't offered (CR 608.2d).
     * Replacements of the same name, controller and effects are one option, the value the first one's permanent id,
     * unless their effects are tied to their sources (each Shared Fate tracks the cards it exiled, CR 607.2b).
     */
    private Map<String, DrawOption> collectStaticDrawReplacementOptions(GameData gameData, UUID playerId) {
        Map<String, DrawOption> options = new LinkedHashMap<>();
        Set<List<Object>> seen = new java.util.HashSet<>();
        for (StaticDrawReplacement replacement : staticDrawReplacements(gameData, playerId)) {
            Permanent source = replacement.source();
            String name = FaceDownVisibility.ref(gameData, source).renderPublic();
            Object sameAs = replacement.effect().tiedToItsSource() ? source.getId() : replacement.effect();
            if (!seen.add(List.of(name, replacement.controllerId(), sameAs))) {
                continue;
            }
            putUnique(options, GameText.of(FaceDownVisibility.ref(gameData, source)), source.getId());
        }
        return options;
    }

    /**
     * One option of a draw replacement source choice: what the drawing player reads for it, naming a face-down
     * object only to who may look at it (CR 708.6), and the source (a permanent, or a next-draw replacement's floating
     * effect) it picks.
     */
    private record DrawOption(GameText label, UUID id) {

        static DrawOption plain(String label, UUID id) {
            return new DrawOption(GameText.plain(label), id);
        }
    }

    /**
     * Adds {@code label}'s option to {@code options}, which are keyed by their public rendering so two sources that
     * read the same to everyone are numbered apart ("Name", "Name (2)") for every reader.
     */
    private static void putUnique(Map<String, DrawOption> options, GameText label, UUID id) {
        String name = label.renderPublic();
        String unique = name;
        GameText uniqueLabel = label;
        for (int suffix = 2; options.containsKey(unique); suffix++) {
            unique = name + " (" + suffix + ")";
            uniqueLabel = GameText.builder().append(label).text(" (" + suffix + ")").build();
        }
        options.put(unique, new DrawOption(uniqueLabel, id));
    }

    private static void putSourceOption(Map<String, DrawOption> options, Permanent source) {
        String name = source.getCard().getName();
        options.putIfAbsent(name, DrawOption.plain(name, source.getId()));
    }

    /**
     * Asks {@code playerId} which of {@code sources} applies to the draw (CR 616.1), each option keyed by its position
     * and answered for the source it picks. {@code instruction} is the instruction to draw cards they would modify, or
     * {@code null} when they would modify one draw.
     */
    private void beginDrawReplacementSourceChoice(GameData gameData, UUID playerId, Map<String, DrawOption> sources,
                                                  PendingCardDraw instruction) {
        Map<String, UUID> sourceIds = new LinkedHashMap<>();
        List<ChoiceOption> options = new ArrayList<>();
        for (DrawOption option : sources.values()) {
            String key = String.valueOf(options.size());
            sourceIds.put(key, option.id());
            options.add(new ChoiceOption(key, option.label()));
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                playerId, null, null,
                new com.github.laxika.magicalvibes.model.ChoiceContext.DrawReplacementSourceChoice(
                        playerId, sourceIds, instruction),
                options, GameText.plain("Choose which replacement effect to apply to this draw.")));
    }

    /** A static draw replacement that applies to a draw: the effect, its permanent and that permanent's controller. */
    private record StaticDrawReplacement(DrawReplacementEffect effect, Permanent source, UUID controllerId) {
    }

    private List<StaticDrawReplacement> staticDrawReplacements(GameData gameData, UUID playerId) {
        Boolean pendingFirstDrawStepDraw = gameData.pendingDrawFirstDrawStepFlags.get(playerId);
        boolean firstDrawStepDraw = pendingFirstDrawStepDraw != null
                ? pendingFirstDrawStepDraw : markFirstDrawStepDraw(gameData, playerId);
        List<StaticDrawReplacement> replacements = new ArrayList<>();
        for (GameQueryService.ActiveStaticEffect<DrawReplacementEffect> active
                : gameQueryService.activeStaticEffects(gameData, DrawReplacementEffect.class)) {
            DrawReplacementEffect effect = active.effect();
            boolean drawerMatches = switch (effect.drawers()) {
                case SELF -> active.controllerId().equals(playerId);
                case OPPONENT -> !active.controllerId().equals(playerId);
                case ANY -> true;
            };
            if (!drawerMatches || active.source().isFaceDown()
                    || (effect.exceptFirstDrawStepDraw() && firstDrawStepDraw)
                    || (effect.cycledCard() != null && !causedByCyclingOf(gameData, playerId, active.source(),
                            effect.cycledCard()))
                    || drawReplacementDeclined(gameData, playerId, active.source().getCard())
                    || (effect.optional() && !searchesAllowed(gameData, active.controllerId(), effect))) {
                continue;
            }
            replacements.add(new StaticDrawReplacement(effect, active.source(), active.controllerId()));
        }
        return replacements;
    }

    /**
     * Whether {@code playerId}'s draw is one a cycling ability of a card matching {@code cycledCard} causes, judged with
     * {@code source}'s card as "this" ("another nonland card"): a condition on the draw's cause (CR 702.29a).
     */
    private boolean causedByCyclingOf(GameData gameData, UUID playerId, Permanent source, CardPredicate cycledCard) {
        Card cycled = cycledCardCausingDraw(gameData, playerId);
        return cycled != null && predicateEvaluationService.matchesCardPredicate(cycled, cycledCard,
                source.getCard().getId(), gameData, gameData.ownerOf(cycled));
    }

    /** Whether each library search among {@code replacement}'s effects is one its controller may make. */
    private boolean searchesAllowed(GameData gameData, UUID controllerId, DrawReplacementEffect replacement) {
        return replacement.effects().stream().noneMatch(effect -> effect instanceof SearchLibraryEffect search
                && search.searchPlayer() instanceof PlayerSubject.You
                && !librarySearchSupport.maySearch(gameData, controllerId, controllerId));
    }

    /**
     * Applies the static draw replacement of the permanent {@code sourcePermanentId} to {@code playerId}'s draw: an
     * optional one is offered to the drawing player first, the draw waiting for the answer. Returns whether one applied.
     */
    private boolean applyStaticDrawReplacement(GameData gameData, UUID playerId, UUID sourcePermanentId) {
        StaticDrawReplacement replacement = staticDrawReplacements(gameData, playerId).stream()
                .filter(candidate -> candidate.source().getId().equals(sourcePermanentId))
                .findFirst().orElse(null);
        if (replacement == null) {
            return false;
        }
        Card source = replacement.source().getCard();
        if (replacement.effect().optional()) {
            GameText.ObjectRef name = FaceDownVisibility.ref(gameData, replacement.source());
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    source,
                    playerId,
                    List.of(replacement.effect()),
                    GameText.builder()
                            .text(replacement.effect().effects().isEmpty()
                                    ? "Skip this draw with " : "Replace this draw with ")
                            .ref(name)
                            .text("?")
                            .build(),
                    null,
                    null,
                    sourcePermanentId));
            return true;
        }
        resolveDrawReplacementEffects(gameData, playerId, source, replacement.controllerId(), sourcePermanentId,
                replacement.effect().effects(), null, 0);
        return true;
    }

    /**
     * The drawing player's answer to an optional static draw replacement ({@link DrawReplacementEffect}) offered for
     * their draw: accepted, its effects happen instead of the draw; declined, it doesn't apply to that draw and the draw
     * goes on through the other replacements.
     */
    public void answerStaticDrawReplacement(GameData gameData, UUID playerId, boolean accepted,
                                            PendingMayAbility offer) {
        if (!accepted) {
            continueDrawAfterDecliningReplacement(gameData, playerId, offer.sourceCard().getId());
            return;
        }
        var replacement = (DrawReplacementEffect) offer.effects().getFirst();
        UUID controllerId = offer.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentController(gameData, offer.sourcePermanentId());
        resolveDrawReplacementEffects(gameData, playerId, offer.sourceCard(),
                controllerId != null ? controllerId : playerId, offer.sourcePermanentId(), replacement.effects(), null, 0);
    }

    private Permanent findRevealCreaturesDrawReplacementSource(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return null;
        }

        for (Permanent permanent : battlefield) {
            if (hasNoAbilities(gameData, permanent)) {
                continue;
            }
            boolean hasEffect = permanent.getCard().getStaticEffects().stream()
                    .anyMatch(effect -> effect instanceof RevealTopCardsCreaturesToHandDrawReplacementEffect);
            if (hasEffect) {
                return permanent;
            }
        }
        return null;
    }

    private Permanent findLookAtTopChooseOneToHandDrawReplacementSource(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return null;
        }

        return gameQueryService.withQueryScope(gameData, () -> {
            for (Permanent permanent : battlefield) {
                boolean hasEffect = gameQueryService.hasActiveStaticEffect(
                        gameData, permanent, LookAtTopCardsChooseOneToHandDrawReplacementEffect.class);
                if (hasEffect) {
                    return permanent;
                }
            }
            return null;
        });
    }

    /**
     * Resolves a top-card hand replacement: look at the top {@code lookCount} cards of the drawing
     * player's library, put one of them into their hand, and put the rest in the effect's declared
     * destination (an async {@link PendingInteraction.LibraryRevealChoice} when a choice is needed).
     *
     * <p>The draw is replaced entirely, so the kept card is put into hand rather than "drawn" (no draw
     * triggers, no cards-drawn bookkeeping), and an empty library does not lose the game — the player
     * simply looks at nothing.
     */
    private void resolveLookAtTopChooseOneToHandDrawReplacement(GameData gameData, UUID playerId, Permanent source) {
        // A prior look from the same multi-card draw is still awaiting a choice; don't stack another
        // interaction over it (consistent with Sages of the Anima's multi-draw handling).
        if (gameData.interaction.isAwaitingInput()) {
            return;
        }

        var replacement = source.getCard().getStaticEffects().stream()
                .filter(effect -> effect instanceof LookAtTopCardsChooseOneToHandDrawReplacementEffect)
                .map(LookAtTopCardsChooseOneToHandDrawReplacementEffect.class::cast)
                .findFirst().orElse(null);
        if (replacement == null) {
            return;
        }
        int lookCount = replacement.lookCount();
        boolean restToGraveyard = replacement.restToGraveyard();

        List<Card> deck = gameData.playerDecks.get(playerId);
        String playerName = gameData.playerIdToName.get(playerId);

        int actual = deck == null ? 0 : Math.min(lookCount, deck.size());
        if (actual == 0) {
            // Library empty — the draw is replaced, so nothing happens and the player does not lose.
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + "'s library is empty; ", source.getCard(), " looks at no cards."));
            log.info("Game {} - {} looks at no cards for {} (empty library)",
                    gameData.id, playerName, source.getCard().getName());
            return;
        }

        List<Card> looked = new ArrayList<>();
        for (int i = 0; i < actual; i++) {
            looked.add(deck.removeFirst());
        }

        gameLogService.append(gameData, GameLog.textCardText(
                playerName + " looks at the top " + actual + " card" + (actual == 1 ? "" : "s")
                        + " of their library with ", source.getCard(), "."));
        log.info("Game {} - {} looks at top {} cards for {}",
                gameData.id, playerName, actual, source.getCard().getName());

        if (actual == 1) {
            // Only one card to look at — it goes to hand, nothing is left for the bottom.
            gameData.addCardToHand(playerId, looked.getFirst());
            gameLogService.append(gameData, GameLog.text(
                    playerName + " puts a card into their hand."));
            return;
        }

        List<UUID> cardIds = looked.stream().map(Card::getId).toList();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                playerId, looked, cardIds, restToGraveyard, true, !restToGraveyard,
                false, false, 0, null, 1,
                restToGraveyard
                        ? "Put one of these cards into your hand and the rest into your graveyard."
                        : "Put one of these cards into your hand and the rest on the bottom of your library in any order.",
                false, 1, false, false, false).withRevealSelected(false));
    }

    /**
     * The first of {@code playerId}'s permanents with Enduring Renewal's replacement that hasn't yet applied to their
     * draw (CR 614.5).
     */
    private Permanent findRevealTopCreatureToGraveyardElseDrawSource(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return null;
        }

        for (Permanent permanent : battlefield) {
            boolean hasEffect = gameQueryService.hasActiveStaticEffect(
                    gameData, permanent, RevealTopCreatureToGraveyardElseDrawReplacementEffect.class);
            if (hasEffect && !drawReplacementDeclined(gameData, playerId, permanent.getCard())) {
                return permanent;
            }
        }
        return null;
    }

    /**
     * Enduring Renewal replacement: reveal the top card of the drawing player's library. If it's a
     * creature card, put it into their graveyard (not drawn). Otherwise, draw a card: a draw of the modified
     * event, to which every other replacement that applies may still apply but this one can't (CR 614.5, 616.1f).
     * An empty library reveals nothing, so the "otherwise" branch applies to a draw from an empty library.
     */
    private void resolveRevealTopCreatureToGraveyardElseDraw(GameData gameData, UUID playerId, Permanent source) {
        List<Card> deck = gameData.playerDecks.get(playerId);
        String playerName = gameData.playerIdToName.get(playerId);

        if (deck == null || deck.isEmpty()) {
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + "'s library is empty; ", source.getCard(), " reveals no cards."));
            log.info("Game {} - {} reveals no cards for {} (empty library)",
                    gameData.id, playerName, source.getCard().getName());
            drawAfterApplying(gameData, playerId, source);
            return;
        }

        Card revealed = deck.getFirst();
        gameLogService.append(gameData, GameLog.builder()
                .text(playerName + " reveals ")
                .card(revealed)
                .text(" with ")
                .card(source.getCard())
                .text(".")
                .build());
        log.info("Game {} - {} reveals {} with {}",
                gameData.id, playerName, revealed.getName(), source.getCard().getName());

        if (gameQueryService.cardHasType(revealed, CardType.CREATURE, gameData)) {
            deck.removeFirst();
            graveyardService.addCardToGraveyard(gameData, playerId, revealed, Zone.LIBRARY);
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + " puts ", revealed, " into their graveyard."));
            log.info("Game {} - {} puts revealed creature {} into graveyard (Enduring Renewal)",
                    gameData.id, playerName, revealed.getName());
        } else {
            drawAfterApplying(gameData, playerId, source);
        }
    }

    /**
     * The draw {@code source}'s replacement made {@code playerId} draw instead of theirs: a draw of the modified event,
     * so the replacements that still apply to it do (CR 616.1f), {@code source}'s not again (CR 614.5).
     */
    private void drawAfterApplying(GameData gameData, UUID playerId, Permanent source) {
        Set<UUID> before = gameData.drawReplacementsAppliedToCurrentDraw.get(playerId);
        Set<UUID> applied = new java.util.HashSet<>(before != null ? before : Set.of());
        applied.add(source.getCard().getId());
        gameData.drawReplacementsAppliedToCurrentDraw.put(playerId, Set.copyOf(applied));
        drawAsModifiedEvent(gameData, () -> resolveCurrentDrawCard(gameData, playerId,
                gameData.pendingDrawFirstDrawStepFlags.get(playerId)));
        // A draw still waiting for an answer resumes with it; a finished one leaves no trace for the player's next draw.
        if (gameData.status != GameStatus.FINISHED && !drawChoicePending(gameData)) {
            if (before != null) {
                gameData.drawReplacementsAppliedToCurrentDraw.put(playerId, before);
            } else {
                gameData.drawReplacementsAppliedToCurrentDraw.remove(playerId);
            }
        }
    }

    /**
     * Sages of the Anima replacement: reveal the top {@code revealCount} cards of the drawing player's
     * library, put every revealed creature card into their hand, and put the rest on the bottom of their
     * library in any order (an async {@link PendingInteraction.LibraryReorder} when two or more remain).
     *
     * <p>The draw is replaced entirely, so the revealed creatures are put into hand rather than "drawn"
     * (no draw triggers, no cards-drawn bookkeeping), and an empty library does not lose the game — the
     * player simply reveals nothing.
     */
    private void resolveRevealCreaturesDrawReplacement(GameData gameData, UUID playerId, Permanent source) {
        // A prior reveal from the same multi-card draw is still awaiting a bottom-order choice; don't
        // stack another interaction over it (consistent with Forbidden Crypt's multi-draw handling).
        if (gameData.interaction.isAwaitingInput()) {
            return;
        }

        int revealCount = source.getCard().getStaticEffects().stream()
                .filter(effect -> effect instanceof RevealTopCardsCreaturesToHandDrawReplacementEffect)
                .map(effect -> ((RevealTopCardsCreaturesToHandDrawReplacementEffect) effect).revealCount())
                .findFirst().orElse(0);

        List<Card> deck = gameData.playerDecks.get(playerId);
        String playerName = gameData.playerIdToName.get(playerId);

        int actual = deck == null ? 0 : Math.min(revealCount, deck.size());
        if (actual == 0) {
            // Library empty — the draw is replaced, so nothing happens and the player does not lose.
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + "'s library is empty; ", source.getCard(), " reveals no cards."));
            log.info("Game {} - {} reveals no cards for {} (empty library)",
                    gameData.id, playerName, source.getCard().getName());
            return;
        }

        List<Card> revealed = new ArrayList<>();
        for (int i = 0; i < actual; i++) {
            revealed.add(deck.removeFirst());
        }

        String revealedNames = revealed.stream().map(Card::getName).collect(Collectors.joining(", "));
        gameLogService.append(gameData, GameLog.textCardText(
                playerName + " reveals " + revealedNames + " with ", source.getCard(), "."));
        log.info("Game {} - {} reveals top {} cards for {}",
                gameData.id, playerName, actual, source.getCard().getName());

        List<Card> creatures = new ArrayList<>();
        List<Card> rest = new ArrayList<>();
        for (Card card : revealed) {
            if (gameQueryService.cardHasType(card, CardType.CREATURE, gameData)) {
                creatures.add(card);
            } else {
                rest.add(card);
            }
        }

        for (Card creature : creatures) {
            gameData.addCardToHand(playerId, creature);
        }
        if (!creatures.isEmpty()) {
            String creatureNames = creatures.stream().map(Card::getName).collect(Collectors.joining(", "));
            gameLogService.append(gameData, GameLog.text(
                    playerName + " puts " + creatureNames + " into their hand."));
        }

        // Put the non-creature cards on the bottom of the library in any order.
        if (rest.size() == 1) {
            deck.add(rest.getFirst());
            gameLogService.append(gameData, GameLog.text(
                    playerName + " puts 1 card on the bottom of their library."));
        } else if (rest.size() >= 2) {
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(
                    playerId, new ArrayList<>(rest), true, playerId,
                    "Put these cards on the bottom of your library in any order (first chosen will be closest to the top)."));
        }
    }

    /**
     * Whether the draw replacement {@code playerId} chose by {@code sourceId} still exists, so
     * {@link #resolveChosenDrawReplacementSource} can apply it: an opponent's collector, a next-draw replacement, a
     * static replacement, a draw redirect, a dredge card, or a permanent that is still on the battlefield; for a whole
     * {@code instruction}, a Quantum Riddler or an opponent's collector that applies to it. Changes nothing.
     */
    public boolean canResolveChosenDrawReplacementSource(GameData gameData, UUID playerId, UUID sourceId,
                                                         PendingCardDraw instruction) {
        if (sourceId == null) {
            return false;
        }
        if (instruction != null) {
            return findQuantumRiddlerDrawReplacementSources(gameData, playerId, instruction.appliedReplacements())
                    .stream().anyMatch(riddler -> riddler.getId().equals(sourceId))
                    || opponentDrawTwoOrMoreReplacementSources(gameData, playerId, instruction.appliedReplacements())
                    .stream().anyMatch(source -> source.sourcePermanentId().equals(sourceId));
        }
        if (gameData.floatingEffectsOnPlayer(playerId, RegisterNextDrawReplacementEffect.class).stream()
                .anyMatch(floating -> floating.id().equals(sourceId))) {
            return true;
        }
        if (staticDrawReplacements(gameData, playerId).stream()
                .anyMatch(candidate -> candidate.source().getId().equals(sourceId))) {
            return true;
        }
        FloatingContinuousEffect drawRedirect = applicableDrawRedirect(gameData, playerId);
        if (drawRedirect != null && drawRedirect.id().equals(sourceId)) {
            return true;
        }
        if (dredgeCards(gameData, playerId).stream().anyMatch(card -> card.getId().equals(sourceId))) {
            return true;
        }
        return gameQueryService.findPermanentById(gameData, sourceId) != null;
    }

    /**
     * Applies the competing draw replacement selected by the player who would draw (CR 616.1), to their whole
     * {@code instruction} to draw cards when there is one, else to their current draw.
     */
    public void resolveChosenDrawReplacementSource(GameData gameData, UUID playerId, UUID sourcePermanentId,
                                                   PendingCardDraw instruction) {
        if (instruction != null) {
            Set<UUID> applied = instruction.appliedReplacements();
            Permanent riddler = findQuantumRiddlerDrawReplacementSources(gameData, playerId, applied).stream()
                    .filter(source -> source.getId().equals(sourcePermanentId))
                    .findFirst().orElse(null);
            if (riddler != null) {
                applyQuantumRiddler(gameData, playerId, instruction.instructionAmount(), applied, riddler);
                return;
            }
            OpponentSource collector = opponentDrawTwoOrMoreReplacementSources(gameData, playerId, applied).stream()
                    .filter(source -> source.sourcePermanentId().equals(sourcePermanentId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("That draw replacement is no longer available"));
            resolveOpponentDrawTwoOrMoreReplacement(gameData, playerId, applied, collector);
            return;
        }
        if (applyNextDrawReplacement(gameData, playerId, sourcePermanentId)
                || applyStaticDrawReplacement(gameData, playerId, sourcePermanentId)) {
            return;
        }
        FloatingContinuousEffect drawRedirect = applicableDrawRedirect(gameData, playerId);
        if (drawRedirect != null && drawRedirect.id().equals(sourcePermanentId)) {
            applyDrawRedirect(gameData, playerId, drawRedirect.controllerId());
            return;
        }
        Card dredgeCard = dredgeCards(gameData, playerId).stream()
                .filter(card -> card.getId().equals(sourcePermanentId))
                .findFirst().orElse(null);
        if (dredgeCard != null) {
            dredgeSupport.dredge(gameData, playerId, dredgeCard);
            return;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (source == null) {
            throw new IllegalStateException("That draw replacement is no longer available");
        }
        Permanent emptyLibrarySource = emptyLibraryDrawReplacementSource(gameData, playerId);
        if (emptyLibrarySource != null && emptyLibrarySource.getId().equals(sourcePermanentId)) {
            resolveEmptyLibraryDrawReplacement(gameData, playerId);
            return;
        }
        Permanent skipSource = findDrawSkipSource(gameData, playerId);
        if (skipSource != null && skipSource.getId().equals(sourcePermanentId)) {
            skipDraw(gameData, playerId);
            return;
        }
        Permanent revealCreaturesSource = findRevealCreaturesDrawReplacementSource(gameData, playerId);
        if (revealCreaturesSource != null && revealCreaturesSource.getId().equals(sourcePermanentId)) {
            resolveRevealCreaturesDrawReplacement(gameData, playerId, revealCreaturesSource);
            return;
        }
        Permanent lookAtTopSource = findLookAtTopChooseOneToHandDrawReplacementSource(gameData, playerId);
        if (lookAtTopSource != null && lookAtTopSource.getId().equals(sourcePermanentId)) {
            resolveLookAtTopChooseOneToHandDrawReplacement(gameData, playerId, lookAtTopSource);
            return;
        }
        Permanent ubaMaskSource = findUbaMaskSource(gameData);
        if (ubaMaskSource != null && ubaMaskSource.getId().equals(sourcePermanentId)) {
            resolveUbaMaskDrawReplacement(gameData, playerId, ubaMaskSource);
            return;
        }
        Permanent enduringRenewalSource = findRevealTopCreatureToGraveyardElseDrawSource(gameData, playerId);
        if (enduringRenewalSource != null && enduringRenewalSource.getId().equals(sourcePermanentId)) {
            resolveRevealTopCreatureToGraveyardElseDraw(gameData, playerId, enduringRenewalSource);
            return;
        }
        Permanent studyCounterSource = findCounterDrawReplacementSource(gameData, playerId, CounterType.STUDY);
        if (studyCounterSource != null && studyCounterSource.getId().equals(sourcePermanentId)) {
            offerStudyCounterDrawReplacement(gameData, playerId, studyCounterSource);
            return;
        }
        Permanent returnFromGraveyardSource = findReturnFromGraveyardInsteadOfDrawSource(gameData, playerId);
        if (returnFromGraveyardSource != null && returnFromGraveyardSource.getId().equals(sourcePermanentId)) {
            resolveReturnFromGraveyardInsteadOfDraw(gameData, playerId);
            return;
        }
        Set<UUID> appliedExtraDrawRedirects = extraDrawRedirectsApplied(gameData, playerId);
        ExtraDrawRedirect extraDrawRedirect = extraDrawRedirects(gameData, playerId, appliedExtraDrawRedirects).stream()
                .filter(redirect -> redirect.source().getId().equals(sourcePermanentId))
                .findFirst().orElse(null);
        if (extraDrawRedirect != null) {
            applyExtraDrawRedirect(gameData, playerId, appliedExtraDrawRedirects, extraDrawRedirect);
            return;
        }
        FirstNonDrawStepDrawReplacement firstNonDrawStep = findFirstNonDrawStepDrawReplacement(gameData, playerId);
        if (firstNonDrawStep != null && firstNonDrawStep.source().getId().equals(sourcePermanentId)) {
            applyFirstNonDrawStepDrawReplacement(gameData, playerId, firstNonDrawStep);
            return;
        }
        if (emptyHandDrawReplacementSources(gameData, playerId).stream()
                .anyMatch(scrivener -> scrivener.getId().equals(sourcePermanentId))
                && performEmptyHandReplacementDraw(gameData, playerId)) {
            return;
        }
        boolean firstDrawStepDraw = Boolean.TRUE.equals(gameData.pendingDrawFirstDrawStepFlags.get(playerId));
        Permanent doublerSource = findDrawDoublerSource(gameData, playerId, firstDrawStepDraw);
        if (doublerSource != null && doublerSource.getId().equals(sourcePermanentId)) {
            applyDrawDoubling(gameData, playerId, doublerSource);
            return;
        }
        applyExileDrawReplacement(gameData, playerId, source);
    }

    private void applyExileDrawReplacement(GameData gameData, UUID playerId, Permanent source) {
        if (source.getCard().getStaticEffects().stream()
                .anyMatch(WinGameOnEmptyLibraryDrawEffect.class::isInstance)) {
            performDrawCard(gameData, playerId);
        } else if (gameQueryService.getActiveStaticEffects(gameData, source).stream()
                .anyMatch(ExileTopCardsMayPlayThisTurnDrawReplacementEffect.class::isInstance)) {
            resolveExileTopCardsMayPlayThisTurnDrawReplacement(gameData, playerId, source);
        } else {
            resolveExileTopCardFaceDownInsteadOfDraw(gameData, playerId, source);
        }
    }

    void performDrawCard(GameData gameData, UUID playerId) {
        performDrawCard(gameData, playerId, false);
    }

    private void performDrawCardAtPosition(GameData gameData, UUID playerId, int position) {
        if (preventDrawIfNeeded(gameData, playerId)) {
            return;
        }

        List<Card> deck = gameData.playerDecks.get(playerId);
        if (deck == null || deck.isEmpty()) {
            performDrawCard(gameData, playerId);
            return;
        }
        if (position < 0 || position >= deck.size()) {
            throw new IllegalArgumentException("Library position is outside the library");
        }

        Card drawn = deck.remove(position);
        completeDrawCard(gameData, playerId, drawn);
    }

    private void performDrawCardFromBottom(GameData gameData, UUID playerId) {
        performDrawCard(gameData, playerId, true);
    }

    private void performDrawCard(GameData gameData, UUID playerId, boolean fromBottom) {
        performDrawCard(gameData, playerId, fromBottom, false);
    }

    /**
     * Draws the top (or bottom) card of {@code playerId}'s library.
     *
     * @param unreplaced whether this is the draw an instruction asked for, unchanged by any replacement effect
     *                   ({@link GameData#unreplacedDrawnCards})
     */
    private void performDrawCard(GameData gameData, UUID playerId, boolean fromBottom, boolean unreplaced) {
        if (preventDrawIfNeeded(gameData, playerId)) {
            return;
        }

        List<Card> deck = gameData.playerDecks.get(playerId);

        if (deck == null || deck.isEmpty()) {
            String logEntry = gameData.playerIdToName.get(playerId) + " has no cards to draw.";
            gameLogService.append(gameData, GameLog.text(logEntry));

            // Check for Laboratory Maniac-style replacement: win instead of lose
            if (hasWinOnEmptyLibraryDraw(gameData, playerId)) {
                UUID opponentId = gameQueryService.getOpponentId(gameData, playerId);
                if (gameOutcomeService.canPlayerWinGame(gameData, playerId)) {
                    String winLog = gameData.playerIdToName.get(playerId) + " wins the game (drew from an empty library with a replacement effect).";
                    gameLogService.append(gameData, GameLog.text(winLog));
                    log.info("Game {} - {} wins (empty library draw replacement)", gameData.id, gameData.playerIdToName.get(playerId));
                    gameOutcomeService.declareWinner(gameData, playerId);
                } else {
                    String blockedLog = gameData.playerIdToName.get(playerId) + "'s win condition is met but " +
                            gameData.playerIdToName.get(opponentId) + " can't lose the game.";
                    gameLogService.append(gameData, GameLog.text(blockedLog));
                    log.info("Game {} - {} empty library win prevented — opponent can't lose", gameData.id, gameData.playerIdToName.get(playerId));
                }
                return;
            }

            // CR 704.5b — player who attempted to draw from an empty library loses the game
            gameData.playersAttemptedDrawFromEmptyLibrary.add(playerId);
            if (!gameData.deferPlayerLossCheck) {
                // Consumed here, not left armed: a replaced loss does not carry over to the next state
                // check, and a replacement that re-arms the flag (Lich's Mirror's seven-card draw) must
                // keep it, so the flag is cleared before the replacement chain runs.
                gameData.playersAttemptedDrawFromEmptyLibrary.remove(playerId);
                if (gameOutcomeService.resolveLoss(gameData, playerId, LossReason.EMPTY_LIBRARY) == LossOutcome.LOSES) {
                    UUID winnerId = gameQueryService.getOpponentId(gameData, playerId);
                    String lossLog = gameData.playerIdToName.get(playerId) + " attempted to draw from an empty library and loses the game.";
                    gameLogService.append(gameData, GameLog.text(lossLog));
                    log.info("Game {} - {} loses (drew from empty library)", gameData.id, gameData.playerIdToName.get(playerId));
                    gameOutcomeService.declareWinner(gameData, winnerId);
                }
            }
            return;
        }

        Card drawn = fromBottom ? deck.removeLast() : deck.removeFirst();
        completeDrawCard(gameData, playerId, drawn, unreplaced);
    }

    private void completeDrawCard(GameData gameData, UUID playerId, Card drawn) {
        completeDrawCard(gameData, playerId, drawn, false);
    }

    private void completeDrawCard(GameData gameData, UUID playerId, Card drawn, boolean unreplaced) {
        drawn = gameData.restoreBombardmentCardForZoneChange(drawn);
        if (unreplaced) {
            gameData.unreplacedDrawnCards.put(drawn.getId(), replacementsAppliedByResolvingPayload(gameData));
        } else {
            gameData.unreplacedDrawnCards.remove(drawn.getId());
        }
        if (playerId.equals(gameData.activePlayerId) && gameData.currentStep == TurnStep.DRAW) {
            gameData.drawStepFirstDrawTaken.add(playerId);
        }
        gameData.addCardToHand(playerId, drawn);

        // The draw's event is the turn's record of it (LibraryHistory): counted from here on, this draw included.
        int cardsDrawnThisTurn = LibraryHistory.cardsDrawn(gameData.turnHistory(), playerId) + 1;

        String logEntry = gameData.playerIdToName.get(playerId) + " draws a card.";
        gameLogService.append(gameData, GameLog.text(logEntry));
        log.info("Game {} - {} draws a card from effect", gameData.id, gameData.playerIdToName.get(playerId));

        gameData.rulesEvents.occur(new LibraryEvent.Drew(playerId, drawn,
                Boolean.TRUE.equals(gameData.pendingDrawFirstDrawStepFlags.get(playerId)), cardsDrawnThisTurn));
        revealDrawnCardByStaticAbilities(gameData, playerId, drawn);
        checkMiracleReveal(gameData, playerId, drawn);
    }

    /**
     * Miracle (CR 702.94a): if the drawn card has a {@link MiracleCast} option and this is the
     * first card the player has drawn this turn, offer to reveal it. Accepting queues the miracle
     * triggered ability ({@link com.github.laxika.magicalvibes.model.effect.MiracleMayCastEffect}).
     */
    private void checkMiracleReveal(GameData gameData, UUID drawingPlayerId, Card drawn) {
        if (LibraryHistory.cardsDrawn(gameData.turnHistory(), drawingPlayerId) != 1) {
            return;
        }
        // Each miracle ability is its own reveal choice (CR 113.2c); the native one is offered first.
        List<MiracleCost> costs = new ArrayList<>();
        drawn.getCastingOption(MiracleCast.class).map(MiracleCast::manaCostString).map(MiracleCost::new)
                .ifPresent(costs::add);
        gameQueryService.grantedMiracleCosts(gameData, drawingPlayerId, drawn).stream()
                .filter(cost -> !costs.contains(cost)).forEach(costs::add);
        for (MiracleCost cost : costs.reversed()) {
            offerMiracleReveal(gameData, drawingPlayerId, drawn, cost, costs.size() > 1);
        }
    }

    private void offerMiracleReveal(GameData gameData, UUID drawingPlayerId, Card drawn, MiracleCost cost,
                                    boolean showsCost) {
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                drawn,
                drawingPlayerId,
                List.of(new MiracleRevealEffect(cost)),
                GameText.builder()
                        .text("Reveal ")
                        .ref(FaceDownVisibility.ref(gameData, drawn))
                        .text(showsCost ? " for its miracle ability (" + cost.description() + ")?"
                                : " for its miracle ability?")
                        .build()
        ));
        log.info("Game {} - offering miracle reveal for {}", gameData.id, drawn.getName());
    }

    /**
     * The static reveal abilities ({@link RevealDrawnCardsEffect}) that apply to this draw: the drawing player reveals
     * the card as they draw it (CR 701.20a), before any later draw of the same instruction (CR 121.2). A permanent's
     * mandatory reveal ("reveal the first card you draw each turn") reveals it at once and triggers the permanent's
     * "whenever you reveal a [card] this way" abilities ({@link #revealDrawnCard}); an optional one ("you may reveal …
     * as you draw it") asks now, during the draw (CR 121.9), and pauses a multi-card draw until it is answered
     * ({@code RevealDrawnCardsHandler}). A face-up plane's reveal ("players reveal each card they draw") is logged.
     */
    private void revealDrawnCardByStaticAbilities(GameData gameData, UUID drawingPlayerId, Card drawn) {
        int drawnThisTurn = LibraryHistory.cardsDrawn(gameData.turnHistory(), drawingPlayerId);
        gameData.forEachBattlefield((controllerId, battlefield) -> {
            for (Permanent perm : new ArrayList<>(battlefield)) {
                // Only a permanent with a reveal of its own is asked for its active static abilities (ability loss).
                if (perm.isFaceDown() || perm.getCard().getStaticEffects().stream()
                        .noneMatch(RevealDrawnCardsEffect.class::isInstance)) {
                    continue;
                }
                for (CardEffect effect : gameQueryService.getActiveStaticEffects(gameData, perm)) {
                    if (!(effect instanceof RevealDrawnCardsEffect reveal)
                            || !revealsDraw(gameData, reveal, perm, controllerId, drawingPlayerId, drawnThisTurn)) {
                        continue;
                    }
                    if (reveal.optional()) {
                        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                                perm.getCard(), drawingPlayerId, List.of(reveal),
                                GameText.builder()
                                        .ref(FaceDownVisibility.ref(gameData, perm))
                                        .text(" - Reveal ")
                                        .ref(FaceDownVisibility.ref(gameData, drawn))
                                        .text("?")
                                        .build(),
                                drawn.getId(), null, perm.getId()));
                    } else {
                        revealDrawnCard(gameData, perm, drawingPlayerId, drawn);
                    }
                }
            }
        });
        if (gameData.planechase == null) {
            return;
        }
        for (PlanarObject object : List.copyOf(gameData.planechase.faceUp)) {
            boolean reveals = object.getCard().getStaticEffects().stream()
                    .anyMatch(effect -> effect instanceof RevealDrawnCardsEffect reveal
                            && reveal.revealer() == RevealDrawnCardsEffect.Revealer.EACH_PLAYER
                            && (!reveal.firstCardEachTurn() || drawnThisTurn == 1));
            if (reveals) {
                logDrawReveal(gameData, drawingPlayerId, drawn, object.getCard());
            }
        }
    }

    /**
     * Whether {@code reveal}, a static ability of {@code perm} controlled by {@code controllerId}, makes the drawing
     * player reveal this draw: the player it names (the controller, the chosen player, anyone), on the turns it names,
     * the first card each turn ({@code drawnThisTurn} counts this draw) or every card.
     */
    private static boolean revealsDraw(GameData gameData, RevealDrawnCardsEffect reveal, Permanent perm,
                                       UUID controllerId, UUID drawingPlayerId, int drawnThisTurn) {
        boolean revealer = switch (reveal.revealer()) {
            case CONTROLLER -> controllerId.equals(drawingPlayerId);
            case CHOSEN_PLAYER -> perm.getChosenPlayerIds().contains(drawingPlayerId);
            case EACH_PLAYER -> true;
        };
        return revealer
                && (!reveal.firstCardEachTurn() || drawnThisTurn == 1)
                && (!reveal.yourTurnsOnly() || controllerId.equals(gameData.activePlayerId));
    }

    /**
     * {@code revealingPlayerId} reveals {@code drawn}, the card they just drew, by {@code source}'s reveal ability: the
     * reveal is logged and, when the player controls {@code source}, the source's "whenever you reveal a [card] this
     * way" abilities trigger for the card ({@code Triggers.youRevealCardThisWay()}, their filter judged on the card), the
     * card the entries' triggering card. One ability for each reveal source (Primitive Etchings' ruling: two reveal the
     * same card and both trigger).
     */
    public void revealDrawnCard(GameData gameData, Permanent source, UUID revealingPlayerId, Card drawn) {
        logDrawReveal(gameData, revealingPlayerId, drawn, source.getCard());
        gameData.rulesEvents.occur(new LibraryEvent.RevealedDrawnCard(revealingPlayerId, source, drawn));
    }

    private boolean hasWinOnEmptyLibraryDraw(GameData gameData, UUID playerId) {
        return findWinOnEmptyLibraryDrawSource(gameData, playerId) != null;
    }

    private Permanent findWinOnEmptyLibraryDrawSource(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return null;
        for (Permanent perm : battlefield) {
            boolean hasEffect = gameQueryService.hasActiveStaticEffect(
                    gameData, perm, WinGameOnEmptyLibraryDrawEffect.class);
            if (hasEffect) return perm;
        }
        return null;
    }

    private void logDrawReveal(GameData gameData, UUID drawingPlayerId, Card drawn, Card sourceCard) {
        String drawerName = gameData.playerIdToName.get(drawingPlayerId);
        gameLogService.append(gameData, GameLog.builder()
                .text(drawerName + " reveals ")
                .card(drawn)
                .text(" with ")
                .card(sourceCard)
                .text(".")
                .build());
    }

    private Permanent findExileTopCardsMayPlayThisTurnDrawReplacementSource(GameData gameData,
                                                                             UUID playerId) {
        return gameQueryService.activeStaticEffects(gameData, playerId,
                        ExileTopCardsMayPlayThisTurnDrawReplacementEffect.class).stream()
                .filter(active -> !active.effect().withoutPayingManaCost())
                .map(GameQueryService.ActiveStaticEffect::source)
                .findFirst()
                .orElse(null);
    }

    private void resolveExileTopCardsMayPlayThisTurnDrawReplacement(GameData gameData, UUID playerId,
                                                                      Permanent source) {
        ExileTopCardsMayPlayThisTurnDrawReplacementEffect replacement = source.getCard()
                .getStaticEffects().stream()
                .filter(ExileTopCardsMayPlayThisTurnDrawReplacementEffect.class::isInstance)
                .map(ExileTopCardsMayPlayThisTurnDrawReplacementEffect.class::cast)
                .filter(effect -> !effect.withoutPayingManaCost())
                .findFirst()
                .orElse(null);
        if (replacement == null) {
            return;
        }

        List<Card> deck = gameData.playerDecks.get(playerId);
        String playerName = gameData.playerIdToName.get(playerId);
        if (deck == null || deck.isEmpty()) {
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + "'s library is empty; ", source.getCard(), " exiles nothing."));
            return;
        }

        int count = Math.min(amountEvaluationService.evaluate(gameData, replacement.count(),
                new com.github.laxika.magicalvibes.service.effect.AmountContext(
                        playerId, source, null, 0, 0)), deck.size());
        for (int i = 0; i < count; i++) {
            Card exiled = deck.removeFirst();
            exileService.exileCard(gameData, playerId, exiled);
            gameData.grantExilePlayPermission(exiled.getId(), playerId, Duration.UNTIL_END_OF_TURN);
        }

        gameLogService.append(gameData, GameLog.textCardText(
                playerName + " exiles " + count + " card" + (count == 1 ? "" : "s")
                        + " from the top of their library with ", source.getCard(),
                " instead of drawing and may play them this turn."));
    }

}
