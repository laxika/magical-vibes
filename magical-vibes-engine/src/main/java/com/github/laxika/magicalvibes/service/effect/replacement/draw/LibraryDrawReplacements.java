package com.github.laxika.magicalvibes.service.effect.replacement.draw;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardFaceDownInsteadOfDrawReplacement;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsMayPlayThisTurnDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsChooseOneToHandDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardsCreaturesToHandDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCreatureToGraveyardElseDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SkipDrawsEffect;
import com.github.laxika.magicalvibes.model.effect.UbaMaskDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.WinGameOnEmptyLibraryDrawEffect;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService.ActiveStaticEffect;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Something else happens to the top of the library instead of the draw, or nothing at all. These apply with an empty
 * library too, which then isn't drawn from (CR 121.6a).
 */
@Component
@Order(1)
class LibraryDrawReplacements extends DrawCandidateSource {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GameOutcomeService gameOutcomeService;
    private final ExileService exileService;
    private final GraveyardService graveyardService;
    private final AmountEvaluationService amountEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final DrawService drawService;

    LibraryDrawReplacements(GameQueryService gameQueryService, GameLogService gameLogService,
                            @Lazy GameOutcomeService gameOutcomeService, @Lazy ExileService exileService,
                            @Lazy GraveyardService graveyardService,
                            @Lazy AmountEvaluationService amountEvaluationService,
                            @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                            @Lazy DrawService drawService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.gameOutcomeService = gameOutcomeService;
        this.exileService = exileService;
        this.graveyardService = graveyardService;
        this.amountEvaluationService = amountEvaluationService;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.drawService = drawService;
    }

    @Override
    protected void collect(GameData gameData, DrawEvent draw, List<DrawReplacement> into) {
        UUID playerId = draw.playerId();
        addFirst(gameData, draw, "SkipDraw",
                gameQueryService.activeStaticEffects(gameData, SkipDrawsEffect.class).stream()
                        .filter(skip -> SubjectResolutionService.namesPlayer(gameData, skip.source(),
                                skip.controllerId(), playerId, skip.effect().players()))
                        .toList(),
                into, (skip, replaced) -> gameLogService.append(gameData,
                        GameLog.text(gameData.playerIdToName.get(playerId) + " skips that draw.")));
        addFirst(gameData, draw, "ExileMayPlay",
                gameQueryService.activeStaticEffects(gameData, playerId,
                                ExileTopCardsMayPlayThisTurnDrawReplacementEffect.class).stream()
                        .filter(exile -> !exile.effect().withoutPayingManaCost())
                        .toList(),
                into, (exile, replaced) -> exileMayPlay(gameData, playerId, exile.source(), exile.effect().count()));
        addFirst(gameData, draw, "ExileFaceDown", mine(gameData, draw, ExileTopCardFaceDownInsteadOfDrawReplacement.class),
                into, (exile, replaced) -> exileFaceDown(gameData, playerId, exile.source()));
        if (library(gameData, playerId).isEmpty()) {
            addFirst(gameData, draw, "WinGame", mine(gameData, draw, WinGameOnEmptyLibraryDrawEffect.class),
                    into, (win, replaced) -> winGame(gameData, playerId));
        }
        addFirst(gameData, draw, "RevealCreatures",
                mine(gameData, draw, RevealTopCardsCreaturesToHandDrawReplacementEffect.class),
                into, (reveal, replaced) -> revealCreatures(gameData, playerId, reveal.source().getCard(),
                        reveal.effect().revealCount()));
        addFirst(gameData, draw, "UbaMask",
                gameQueryService.activeStaticEffects(gameData, UbaMaskDrawReplacementEffect.class),
                into, (mask, replaced) -> exileFaceUp(gameData, playerId, mask.source()));
        addFirst(gameData, draw, "LookAtTop",
                mine(gameData, draw, LookAtTopCardsChooseOneToHandDrawReplacementEffect.class),
                into, (look, replaced) -> lookAtTop(gameData, playerId, look.source().getCard(), look.effect()));
        addFirst(gameData, draw, "RevealTop",
                mine(gameData, draw, RevealTopCreatureToGraveyardElseDrawReplacementEffect.class),
                into, (reveal, replaced) -> revealTopElseDraw(gameData, replaced, reveal.source().getCard()));
    }

    private <T extends CardEffect> List<ActiveStaticEffect<T>> mine(GameData gameData, DrawEvent draw, Class<T> type) {
        return gameQueryService.activeStaticEffects(gameData, draw.playerId(), type);
    }

    private static List<Card> library(GameData gameData, UUID playerId) {
        return gameData.playerDecks.getOrDefault(playerId, List.of());
    }

    /** Takes the top {@code count} cards of the library, or as many as there are, for {@code source}'s replacement. */
    private List<Card> takeTop(GameData gameData, UUID playerId, int count, Card source, String nothingDone) {
        List<Card> library = library(gameData, playerId);
        if (library.isEmpty()) {
            gameLogService.append(gameData, GameLog.textCardText(
                    gameData.playerIdToName.get(playerId) + "'s library is empty; ", source, nothingDone));
            return List.of();
        }
        List<Card> top = library.subList(0, Math.min(count, library.size()));
        List<Card> taken = new ArrayList<>(top);
        top.clear();
        return taken;
    }

    /** "You win the game instead", which can be impossible: the draw is replaced all the same. */
    private void winGame(GameData gameData, UUID playerId) {
        if (gameOutcomeService.canPlayerWinGame(gameData, playerId)) {
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId)
                    + " wins the game (drew from an empty library with a replacement effect)."));
            gameOutcomeService.declareWinner(gameData, playerId);
        } else {
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId)
                    + "'s win condition is met but "
                    + gameData.playerIdToName.get(gameQueryService.getOpponentId(gameData, playerId))
                    + " can't lose the game."));
        }
    }

    private void exileMayPlay(GameData gameData, UUID playerId, Permanent source, DynamicAmount amount) {
        int count = amountEvaluationService.evaluate(gameData, amount, new AmountContext(playerId, source, null, 0, 0));
        List<Card> exiled = takeTop(gameData, playerId, count, source.getCard(), " exiles nothing.");
        for (Card card : exiled) {
            exileService.exileCard(gameData, playerId, card);
            gameData.grantExilePlayPermission(card.getId(), playerId, Duration.UNTIL_END_OF_TURN);
        }
        if (!exiled.isEmpty()) {
            gameLogService.append(gameData, GameLog.textCardText(gameData.playerIdToName.get(playerId) + " exiles "
                            + exiled.size() + " card" + (exiled.size() == 1 ? "" : "s")
                            + " from the top of their library with ", source.getCard(),
                    " instead of drawing and may play them this turn."));
        }
    }

    private void exileFaceDown(GameData gameData, UUID playerId, Permanent source) {
        for (Card card : takeTop(gameData, playerId, 1, source.getCard(), " exiles nothing.")) {
            exileService.exileCardFaceDown(gameData, playerId, card, source.getId());
            gameLogService.append(gameData, GameLog.builder()
                    .text(gameData.playerIdToName.get(playerId) + " exiles a card face down with ")
                    .card(source.getCard())
                    .text(" instead of drawing.")
                    .build());
        }
    }

    /** Uba Mask: the card is exiled face up, tracked against the Mask, and who would have drawn it may play it this turn. */
    private void exileFaceUp(GameData gameData, UUID playerId, Permanent source) {
        for (Card card : takeTop(gameData, playerId, 1, source.getCard(), " exiles nothing.")) {
            exileService.exileCard(gameData, playerId, card, source.getId());
            gameData.grantExilePlayPermission(card.getId(),
                    new ExilePlayPermissionEffect(playerId).withStaticSourcePermanentId(source.getId()),
                    null, playerId, Duration.UNTIL_END_OF_TURN);
            gameLogService.append(gameData, GameLog.builder()
                    .text(gameData.playerIdToName.get(playerId) + " exiles ").card(card)
                    .text(" face up with ").card(source.getCard())
                    .text(" instead of drawing (may play it this turn).").build());
        }
    }

    /**
     * Sages of the Anima: the revealed creature cards are put into the hand, not drawn, and the rest on the bottom of
     * the library in any order.
     */
    private void revealCreatures(GameData gameData, UUID playerId, Card source, int revealCount) {
        List<Card> revealed = takeTop(gameData, playerId, revealCount, source, " reveals no cards.");
        if (revealed.isEmpty()) {
            return;
        }
        String playerName = gameData.playerIdToName.get(playerId);
        gameLogService.append(gameData, GameLog.textCardText(
                playerName + " reveals " + names(revealed) + " with ", source, "."));
        List<Card> creatures = new ArrayList<>();
        List<Card> rest = new ArrayList<>();
        for (Card card : revealed) {
            (gameQueryService.cardHasType(card, CardType.CREATURE, gameData) ? creatures : rest).add(card);
        }
        creatures.forEach(creature -> gameData.addCardToHand(playerId, creature));
        if (!creatures.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(
                    playerName + " puts " + names(creatures) + " into their hand."));
        }
        if (rest.size() == 1) {
            gameData.playerDecks.get(playerId).add(rest.getFirst());
            gameLogService.append(gameData, GameLog.text(
                    playerName + " puts 1 card on the bottom of their library."));
        } else if (rest.size() >= 2) {
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(
                    playerId, rest, true, playerId,
                    "Put these cards on the bottom of your library in any order (first chosen will be closest to the top)."));
        }
    }

    private static String names(List<Card> cards) {
        return cards.stream().map(Card::getName).collect(Collectors.joining(", "));
    }

    /**
     * "Look at the top N cards of your library. Put one of them into your hand and the rest" on the bottom or into the
     * graveyard: the kept card is put into the hand, not drawn.
     */
    private void lookAtTop(GameData gameData, UUID playerId, Card source,
                           LookAtTopCardsChooseOneToHandDrawReplacementEffect replacement) {
        List<Card> looked = takeTop(gameData, playerId, replacement.lookCount(), source, " looks at no cards.");
        if (looked.isEmpty()) {
            return;
        }
        String playerName = gameData.playerIdToName.get(playerId);
        gameLogService.append(gameData, GameLog.textCardText(
                playerName + " looks at the top " + looked.size() + " card" + (looked.size() == 1 ? "" : "s")
                        + " of their library with ", source, "."));
        if (looked.size() == 1) {
            gameData.addCardToHand(playerId, looked.getFirst());
            gameLogService.append(gameData, GameLog.text(playerName + " puts a card into their hand."));
            return;
        }
        boolean restToGraveyard = replacement.restToGraveyard();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                playerId, looked, looked.stream().map(Card::getId).toList(), restToGraveyard, true, !restToGraveyard,
                false, false, 0, null, 1,
                restToGraveyard
                        ? "Put one of these cards into your hand and the rest into your graveyard."
                        : "Put one of these cards into your hand and the rest on the bottom of your library in any order.",
                false, 1, false, false, false).withRevealSelected(false));
    }

    /**
     * Enduring Renewal: "reveal the top card of your library instead. If it's a creature card, put it into your
     * graveyard. Otherwise, draw a card", an empty library's draw included.
     */
    private void revealTopElseDraw(GameData gameData, DrawEvent draw, Card source) {
        UUID playerId = draw.playerId();
        String playerName = gameData.playerIdToName.get(playerId);
        List<Card> library = library(gameData, playerId);
        if (library.isEmpty()) {
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + "'s library is empty; ", source, " reveals no cards."));
        } else {
            Card revealed = library.getFirst();
            gameLogService.append(gameData, GameLog.builder()
                    .text(playerName + " reveals ").card(revealed).text(" with ").card(source).text(".").build());
            if (gameQueryService.cardHasType(revealed, CardType.CREATURE, gameData)) {
                library.removeFirst();
                graveyardService.addCardToGraveyard(gameData, playerId, revealed, Zone.LIBRARY);
                gameLogService.append(gameData, GameLog.textCardText(
                        playerName + " puts ", revealed, " into their graveyard."));
                return;
            }
        }
        drawService.resolveDrawCards(gameData, playerId, 1, draw.spentKeys());
    }
}
