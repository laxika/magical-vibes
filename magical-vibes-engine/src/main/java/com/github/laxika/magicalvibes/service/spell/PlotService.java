package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Plots a card, from its owner's hand or the top of their library: exiles it for its plot cost (CR 116.2k). */
@Service
@RequiredArgsConstructor
public class PlotService {

    private final CastingCostService castingCostService;
    private final CastingPermissionService castingPermissionService;
    private final PrePaymentQuestions prePaymentQuestions;
    private final SpecialActionPayments specialActionPayments;
    private final GameLogService gameLogService;
    private final GameMutationCoordinator mutationCoordinator;

    /**
     * Plots the card at {@code cardIndex} of {@code player}'s hand, which has plot: exiles it for its plot cost, a
     * special action taken any time its owner has priority during their own main phase while the stack is empty
     * (CR 116.2k, 702.170a).
     */
    public void plotCard(GameData gameData, Player player, int cardIndex) {
        UUID playerId = player.getId();
        if (gameData.castSourceOf(playerId) != null || playerId.equals(gameData.commandCastPlayerId)
                || gameData.isForeignHandPlay(playerId)) {
            throw new IllegalStateException("Plot is only available from your own hand");
        }
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null || cardIndex < 0 || cardIndex >= hand.size()) {
            throw new IllegalArgumentException("Invalid card index");
        }
        plotCardFromHand(gameData, player, cardIndex);
    }

    /**
     * Plots the top card of {@code player}'s library, as a permission to plot nonland cards from there allows: a
     * special action like plotting from hand (CR 116.2k, 702.170a), taken only at sorcery speed, paying its plot cost.
     */
    public void plotFromLibraryTop(GameData gameData, Player player) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        UUID playerId = player.getId();
        List<Card> library = gameData.playerDecks.getOrDefault(playerId, List.of());
        if (library.isEmpty()) {
            throw new IllegalStateException("Library is empty");
        }
        Card card = library.getFirst();
        if (!castingPermissionService.canPlotNonlandCardsFromTopOfLibrary(gameData, playerId, card)) {
            throw new IllegalStateException("The top card of your library can't be plotted");
        }
        if (!CastLegality.isPlotTiming(gameData, playerId)) {
            throw new IllegalStateException("A card can be plotted only at sorcery speed");
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        plot(gameData, player, card, castingCostService.libraryTopPlotCost(gameData, playerId, card, pool,
                specialActionPayments.context(gameData, playerId, pool, new ManaPaidFor.SpecialAction())), 0, true);
    }

    /**
     * Plots again the card {@code replay} names, stopped before its plot cost was paid (a special action, CR 116.2k),
     * once every death replacement asked about the Lich's Duel Mastery its Phyrexian mana paid with life would
     * sacrifice is chosen, while the card is still where it was.
     */
    public void plotAfterLifeCostAnswers(GameData gameData, GameData.PlotReplay replay) {
        if (replay.fromLibraryTop()) {
            List<Card> library = gameData.playerDecks.getOrDefault(replay.player().getId(), List.of());
            if (library.isEmpty() || !library.getFirst().getId().equals(replay.cardId())) {
                throw new IllegalStateException("The card to plot left the top of its owner's library");
            }
            plotFromLibraryTop(gameData, replay.player());
            return;
        }
        List<Card> hand = gameData.playerHands.getOrDefault(replay.player().getId(), List.of());
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).getId().equals(replay.cardId())) {
                plotCardFromHand(gameData, replay.player(), i);
                return;
            }
        }
        throw new IllegalStateException("The card to plot left its owner's hand");
    }

    private void plotCardFromHand(GameData gameData, Player player, int cardIndex) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        UUID playerId = player.getId();
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null || cardIndex < 0 || cardIndex >= hand.size()) {
            throw new IllegalArgumentException("Invalid card index");
        }
        if (!CastLegality.isPlotTiming(gameData, playerId)) {
            throw new IllegalStateException("A card can be plotted only at sorcery speed");
        }
        Card card = hand.get(cardIndex);
        ManaCost plotCost = castingCostService.handPlotCost(gameData, playerId, card)
                .orElseThrow(() -> new IllegalStateException("Card does not have plot"));
        int modifier = castingCostService.getPlotCostModifier(gameData, playerId, card);
        plot(gameData, player, card, plotCost, modifier, false);
    }

    /**
     * Pays {@code plotCost}, its generic mana changed by {@code modifier}, and exiles {@code card} plotted from its
     * player's hand, or from the top of their library when {@code fromLibraryTop}. When the life its Phyrexian mana
     * takes would sacrifice a Lich's Duel Mastery with death replacements to choose among, it stops before paying to
     * ask them and is made again once they are answered.
     */
    private void plot(GameData gameData, Player player, Card card, ManaCost plotCost, int modifier,
                      boolean fromLibraryTop) {
        UUID playerId = player.getId();
        ManaPool pool = gameData.playerManaPools.get(playerId);
        // Plotting is a special action (CR 116.2k).
        ManaSpendContext context = specialActionPayments.context(gameData, playerId, pool,
                new ManaPaidFor.SpecialAction());
        if (pool == null || !plotCost.canPay(pool, context, modifier)) {
            throw new NotEnoughManaException("Not enough mana to pay plot cost");
        }
        if (prePaymentQuestions.ask(gameData, player, Set.of(),
                SpecialActionPayments.lifePayments(plotCost, pool, context, modifier))) {
            gameData.pendingDeathReplacementChoiceReplay = new GameData.PlotReplay(
                    player, card.getId(), fromLibraryTop);
            mutationCoordinator.invalidateAllPlayerViews(gameData);
            return;
        }
        gameData.priorityPassedBy.clear();
        specialActionPayments.pay(gameData, playerId, plotCost, pool, context, modifier);
        (fromLibraryTop ? gameData.playerDecks : gameData.playerHands).get(playerId).remove(card);
        gameData.addToExile(playerId, card);
        gameData.plottedCardIds.add(card.getId());
        ActionEvents.plotted(gameData, playerId, card);
        gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " plots ", card,
                fromLibraryTop ? " from the top of their library." : "."));
        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }
}
