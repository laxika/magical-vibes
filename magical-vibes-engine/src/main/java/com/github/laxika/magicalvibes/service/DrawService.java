package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.MiracleCast;
import com.github.laxika.magicalvibes.model.MiracleCost;
import com.github.laxika.magicalvibes.model.PendingCardDraw;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawFromBottomOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.DrawRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.MiracleRevealEffect;
import com.github.laxika.magicalvibes.model.effect.PlayWithTopCardRevealedEffect;
import com.github.laxika.magicalvibes.model.effect.RevealDrawnCardsEffect;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.model.replacement.DrawInstructionEvent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.DredgeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.replacement.draw.DrawCandidateSource;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.outcome.LossOutcome;
import com.github.laxika.magicalvibes.service.outcome.LossReason;
import com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Drawing cards. An instruction to draw first meets the effects that modify its number of cards, then each of its cards
 * is a draw of its own, which other effects may replace (CR 121.2, 121.2a, 121.6): both are events of {@link
 * ReplacementOrderService}. While a choice about a draw is open, the draws after it wait in {@code
 * GameData.pendingCardDraws}.
 */
@Slf4j
@Component
public class DrawService {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GameOutcomeService gameOutcomeService;
    // @Lazy to break the constructor cycle DrawService → InteractionHandlerRegistry →
    // (graveyard/card choice handlers) → DrawService.
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    // @Lazy: handler → InputCompletionService → … can reach back into draw/resolution paths.
    private final LifeSupport lifeSupport;
    private final DredgeSupport dredgeSupport;
    private final ReplacementOrderService replacementOrderService;

    public DrawService(GameQueryService gameQueryService,
                       GameLogService gameLogService,
                       GameOutcomeService gameOutcomeService,
                       @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                       @Lazy LifeSupport lifeSupport,
                       DredgeSupport dredgeSupport,
                       @Lazy ReplacementOrderService replacementOrderService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.gameOutcomeService = gameOutcomeService;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.lifeSupport = lifeSupport;
        this.dredgeSupport = dredgeSupport;
        this.replacementOrderService = replacementOrderService;
    }

    public void resolveDrawCard(GameData gameData, UUID playerId) {
        resolveDrawCards(gameData, playerId, 1);
    }

    public void resolveDrawCards(GameData gameData, UUID playerId, int amount) {
        resolveDrawCards(gameData, playerId, amount, replacementsAppliedByResolvingPayload(gameData));
    }

    /**
     * Performs one instruction to draw {@code amount} cards, of an event {@code appliedReplacements} already modified
     * (CR 614.5). While a choice about an earlier draw is open the instruction waits whole.
     */
    public void resolveDrawCards(GameData gameData, UUID playerId, int amount, Set<String> appliedReplacements) {
        if (amount <= 0) {
            return;
        }
        DrawInstructionEvent instruction = new DrawInstructionEvent(playerId, amount, appliedReplacements);
        if (drawChoicePending(gameData)) {
            gameData.pendingCardDraws.addLast(new PendingCardDraw.Instruction(instruction));
            return;
        }
        beforeWaitingDraws(gameData, () -> goOnWithInstruction(gameData,
                replacementOrderService.run(gameData, instruction)));
    }

    /**
     * The replacements that already applied to the event a draw the resolving entry makes is part of: the resolving
     * entry is a draw replacement's payload, whose draws are draws of the modified event (CR 614.5); else none.
     */
    private static Set<String> replacementsAppliedByResolvingPayload(GameData gameData) {
        StackEntry resolving = gameData.resolvingEntry;
        return resolving != null && resolving.isDrawReplacement() ? resolving.getDrawReplacementsApplied() : Set.of();
    }

    /**
     * Performs one draw through the replacement effects that still apply to it. When only dredge does, the player picks
     * the card to dredge from their graveyard or draws, since dredge is optional (CR 702.52a); beside other
     * replacements each such card is an option of its own (CR 616.1).
     */
    public void draw(GameData gameData, DrawEvent draw) {
        if (preventDrawIfNeeded(gameData, draw.playerId())) {
            return;
        }
        List<ReplacementOption> options = replacementOrderService.options(gameData, draw);
        if (options.isEmpty()) {
            beforeWaitingDraws(gameData, () -> drawFromLibrary(gameData, draw));
        } else if (options.stream().allMatch(option -> DredgeSupport.isKey(option.key()))) {
            dredgeSupport.offer(gameData, draw);
        } else {
            beforeWaitingDraws(gameData, () -> goOnWithDraw(gameData, replacementOrderService.run(gameData, draw)));
        }
    }

    /** Applies the replacement the drawing player picked for their draw or their whole draw instruction (CR 616.1). */
    public void answerReplacementOrder(GameData gameData, ChoiceContext.ReplacementEffectOrder order, String key) {
        beforeWaitingDraws(gameData, () -> {
            if (order.event() instanceof DrawInstructionEvent) {
                goOnWithInstruction(gameData, replacementOrderService.answer(gameData, order, key));
            } else {
                goOnWithDraw(gameData, replacementOrderService.answer(gameData, order, key));
            }
        });
    }

    private void goOnWithInstruction(GameData gameData,
                                     ReplacementOrderService.Outcome<DrawInstructionEvent> outcome) {
        if (outcome instanceof ReplacementOrderService.Outcome.Completed<DrawInstructionEvent>(var instruction)) {
            performDraws(gameData, instruction);
        }
    }

    /** Draws the card unless an effect replaced the draw or a choice about it is open. */
    private void goOnWithDraw(GameData gameData, ReplacementOrderService.Outcome<DrawEvent> outcome) {
        if (outcome instanceof ReplacementOrderService.Outcome.Completed<DrawEvent>(var draw) && !draw.replaced()) {
            drawFromLibrary(gameData, draw);
        }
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
    private void performDraws(GameData gameData, DrawInstructionEvent instruction) {
        int amount = instruction.amount();
        DrawEvent draw = DrawEvent.of(instruction.playerId(), instruction.appliedKeys());
        for (int i = 0; i < amount && gameData.status != GameStatus.FINISHED; i++) {
            draw(gameData, draw);
            if (drawChoicePending(gameData)) {
                for (int remaining = i + 1; remaining < amount; remaining++) {
                    gameData.pendingCardDraws.addLast(new PendingCardDraw.OneDraw(draw));
                }
                beginPausingDrawMayAbility(gameData);
                break;
            }
            if (i + 1 < amount) {
                logIntermediateRevealedTopCard(gameData, instruction.playerId());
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
            switch (gameData.pendingCardDraws.removeFirst()) {
                case PendingCardDraw.OneDraw(DrawEvent draw) -> draw(gameData, draw);
                case PendingCardDraw.Instruction(DrawInstructionEvent instruction) ->
                        beforeWaitingDraws(gameData, () -> goOnWithInstruction(gameData,
                                replacementOrderService.run(gameData, instruction)));
                case PendingCardDraw.LifeLoss lifeLoss -> loseLifeAfterDraws(gameData, lifeLoss);
            }
        }
    }

    /** The "and you lose 1 life" of a replaced draw, after the draws it made: it waits with them. */
    public void loseLifeAfterDraws(GameData gameData, PendingCardDraw.LifeLoss lifeLoss) {
        if (gameData.status == GameStatus.FINISHED) {
            return;
        }
        if (drawChoicePending(gameData)) {
            gameData.pendingCardDraws.addLast(lifeLoss);
            return;
        }
        UUID playerId = lifeLoss.playerId();
        DepartureIntent sacrifice = gameQueryService.canPlayerLoseLife(gameData, playerId)
                ? lifeSupport.lifeLossSacrifice(gameData, playerId) : null;
        lifeSupport.applyLifeLoss(gameData, playerId, 1, lifeLoss.source());
        if (sacrifice != null) {
            DepartureService.discardAnsweredEventBatch(gameData, sacrifice);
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
        return gameData.hasHeldMoves() || gameData.interaction.isAwaitingInput()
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

    /** Draws the card, once no replacement effect applies: the top one, or from where an effect makes the player draw. */
    private void drawFromLibrary(GameData gameData, DrawEvent draw) {
        UUID playerId = draw.playerId();
        List<Card> deck = gameData.playerDecks.get(playerId);
        if (deck == null || deck.isEmpty()) {
            drawFromEmptyLibrary(gameData, playerId);
            return;
        }
        DrawFromBottomOfLibraryEffect.From from = drawPosition(gameData, playerId);
        if (from == DrawFromBottomOfLibraryEffect.From.ANY_POSITION) {
            interactionHandlerRegistry.begin(gameData,
                    new PendingInteraction.DrawFromLibraryPositionChoice(draw, deck.size()));
            return;
        }
        completeDrawCard(gameData, draw, from != null ? deck.removeLast() : deck.removeFirst());
    }

    /** Performs {@code draw} after its player chose the card's one-based position in their library. */
    public void drawFromLibraryPosition(GameData gameData, DrawEvent draw, int position) {
        if (preventDrawIfNeeded(gameData, draw.playerId())) {
            return;
        }
        List<Card> deck = gameData.playerDecks.get(draw.playerId());
        if (deck == null || deck.isEmpty()) {
            drawFromEmptyLibrary(gameData, draw.playerId());
            return;
        }
        if (position < 1 || position > deck.size()) {
            throw new IllegalArgumentException("Library position is outside the library");
        }
        completeDrawCard(gameData, draw, deck.remove(position - 1));
    }

    /** CR 704.5b: a player who attempted to draw from an empty library loses the game. */
    private void drawFromEmptyLibrary(GameData gameData, UUID playerId) {
        String playerName = gameData.playerIdToName.get(playerId);
        gameLogService.append(gameData, GameLog.text(playerName + " has no cards to draw."));
        if (gameData.deferPlayerLossCheck) {
            gameData.playersAttemptedDrawFromEmptyLibrary.add(playerId);
            return;
        }
        // Not left armed: a replaced loss does not carry over to the next state check, and a replacement that arms the
        // flag again (Lich's Mirror's seven-card draw) must keep it.
        gameData.playersAttemptedDrawFromEmptyLibrary.remove(playerId);
        if (gameOutcomeService.resolveLoss(gameData, playerId, LossReason.EMPTY_LIBRARY) == LossOutcome.LOSES) {
            gameLogService.append(gameData, GameLog.text(playerName
                    + " attempted to draw from an empty library and loses the game."));
            log.info("Game {} - {} loses (drew from empty library)", gameData.id, playerName);
            gameOutcomeService.declareWinner(gameData, gameQueryService.getOpponentId(gameData, playerId));
        }
    }

    private void completeDrawCard(GameData gameData, DrawEvent draw, Card fromLibrary) {
        UUID playerId = draw.playerId();
        Card drawn = gameData.restoreBombardmentCardForZoneChange(fromLibrary);
        gameData.turnRecords.replacementsAppliedToDraw.put(drawn.getId(), draw.appliedKeys());
        boolean firstOfDrawStep = DrawCandidateSource.isFirstOfDrawStep(gameData, playerId);
        if (firstOfDrawStep) {
            gameData.turnRecords.drawStepFirstDrawTaken.add(playerId);
        }
        gameData.addCardToHand(playerId, drawn);

        // The draw's event is the turn's record of it (LibraryHistory): counted from here on, this draw included.
        int cardsDrawnThisTurn = LibraryHistory.cardsDrawn(gameData.turnHistory(), playerId) + 1;

        String logEntry = gameData.playerIdToName.get(playerId) + " draws a card.";
        gameLogService.append(gameData, GameLog.text(logEntry));
        log.info("Game {} - {} draws a card from effect", gameData.id, gameData.playerIdToName.get(playerId));

        gameData.rulesEvents.occur(new LibraryEvent.Drew(playerId, drawn, firstOfDrawStep, cardsDrawnThisTurn));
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
}
