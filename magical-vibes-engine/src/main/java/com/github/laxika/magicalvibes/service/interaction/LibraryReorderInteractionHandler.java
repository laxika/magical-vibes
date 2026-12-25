package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.WarpWorldService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Lazy;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Handles library reorder interactions ("put these cards on the top/bottom of your library in
 * any order"): prompts with the held-out cards and, on answer, validates the permutation and
 * puts the cards back, then continues any queued bottom-reorders (Warp World). The answer to an order with a context
 * goes to that context's continuation instead.
 */
@Slf4j
@Component
public class LibraryReorderInteractionHandler implements InteractionHandler<PendingInteraction.LibraryReorder> {

    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.planar.PlanechaseService planechase;
    private final GameLogService gameLogService;
    private final WarpWorldService warpWorldService;
    private final InputCompletionService inputCompletionService;
    private final DrawService drawService;
    private final ChoiceContinuationRegistry choiceContinuationRegistry;

    @Autowired
    public LibraryReorderInteractionHandler(GameLogService gameLogService,
                                            WarpWorldService warpWorldService,
                                            InputCompletionService inputCompletionService,
                                            @Lazy DrawService drawService,
                                            ChoiceContinuationRegistry choiceContinuationRegistry) {
        this.gameLogService = gameLogService;
        this.warpWorldService = warpWorldService;
        this.inputCompletionService = inputCompletionService;
        this.drawService = drawService;
        this.choiceContinuationRegistry = choiceContinuationRegistry;
    }

    public LibraryReorderInteractionHandler(GameLogService gameLogService,
                                            WarpWorldService warpWorldService,
                                            InputCompletionService inputCompletionService) {
        this(gameLogService, warpWorldService, inputCompletionService, null, null);
    }

    @Override
    public Class<PendingInteraction.LibraryReorder> handledType() {
        return PendingInteraction.LibraryReorder.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.CardOrder.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player, PendingInteraction.LibraryReorder interaction,
                             InteractionAnswer answer) {
        List<Integer> cardOrder = ((InteractionAnswer.CardOrder) answer).cardOrder();
        if (!player.getId().equals(interaction.playerId())) {
            throw new IllegalStateException("Not your turn to reorder");
        }

        List<Card> reorderCards = interaction.cards();
        int count = reorderCards.size();

        if (cardOrder.size() != count) {
            throw new IllegalStateException("Must specify order for all " + count + " cards");
        }

        // Validate that cardOrder is a permutation of 0..count-1
        Set<Integer> seen = new HashSet<>();
        for (int idx : cardOrder) {
            if (idx < 0 || idx >= count) {
                throw new IllegalStateException("Invalid card index: " + idx);
            }
            if (!seen.add(idx)) {
                throw new IllegalStateException("Duplicate card index: " + idx);
            }
        }

        if (interaction.context() != null) {
            choiceContinuationRegistry.completeCardOrder(gameData, player, interaction,
                    cardOrder.stream().map(reorderCards::get).toList());
            return;
        }

        if (interaction.destinationZone() != null) {
            UUID zoneOwnerId = interaction.deckOwnerId() == null ? player.getId() : interaction.deckOwnerId();
            List<Card> zone = switch (interaction.destinationZone()) {
                case GRAVEYARD -> gameData.playerGraveyards.get(zoneOwnerId);
                case LIBRARY -> gameData.playerDecks.get(zoneOwnerId);
                default -> throw new IllegalStateException("Unsupported reorder destination");
            };
            Set<UUID> componentIds = reorderCards.stream().map(Card::getId)
                    .collect(java.util.stream.Collectors.toSet());
            int firstIndex = -1;
            for (int index = 0; index < zone.size(); index++) {
                if (componentIds.contains(zone.get(index).getId())) {
                    firstIndex = index;
                    break;
                }
            }
            List<Card> ordered = cardOrder.stream().map(reorderCards::get)
                    .filter(card -> zone.stream().anyMatch(present -> present.getId().equals(card.getId())))
                    .toList();
            zone.removeIf(card -> componentIds.contains(card.getId()));
            if (firstIndex >= 0) {
                zone.addAll(Math.min(firstIndex, zone.size()), ordered);
            }
            gameData.interaction.clearAwaitingInput();
            gameLogService.append(gameData, GameLog.text(player.getUsername()
                    + " orders the cards in their "
                    + interaction.destinationZone().name().toLowerCase(java.util.Locale.ROOT) + "."));
            inputCompletionService.finish(gameData);
            return;
        }

        if (interaction.planarDeck()) {
            if (gameData.planechase == null) {
                throw new IllegalStateException("No planar deck is active");
            }
            for (int i = 0; i < count; i++) {
                gameData.planechase.deck.add(reorderCards.get(cardOrder.get(i)));
            }
            gameData.interaction.clearAwaitingInput();
            gameLogService.append(gameData, GameLog.text(
                    player.getUsername() + " puts " + count + " cards on the bottom of the planar deck."));
            inputCompletionService.finish(gameData);
            return;
        }

        if (interaction.planar()) {
            var departing = List.copyOf(gameData.planechase.faceUp);
            gameData.interaction.clearAwaitingInput();
            planechase.finishPlaneswalk(gameData, cardOrder.stream().map(departing::get).toList());
            inputCompletionService.finish(gameData);
            return;
        }

        // Apply the reorder: replace top N cards of deck with the reordered ones
        UUID reorderDeckOwnerId = interaction.deckOwnerId() != null ? interaction.deckOwnerId() : player.getId();
        List<Card> deck = gameData.playerDecks.get(reorderDeckOwnerId);

        if (interaction.topCardIds() != null) {
            Set<UUID> topCardIds = new HashSet<>(interaction.topCardIds());
            Set<UUID> reorderCardIds = reorderCards.stream().map(Card::getId).collect(java.util.stream.Collectors.toSet());
            if (topCardIds.size() != interaction.topCardIds().size()
                    || !reorderCardIds.containsAll(topCardIds)) {
                throw new IllegalStateException("Invalid top-card partition");
            }

            List<Card> orderedCards = cardOrder.stream().map(reorderCards::get).toList();
            List<Card> topCards = orderedCards.stream()
                    .filter(card -> topCardIds.contains(card.getId()))
                    .toList();
            List<Card> bottomCards = orderedCards.stream()
                    .filter(card -> !topCardIds.contains(card.getId()))
                    .toList();
            deck.addAll(0, topCards);
            deck.addAll(bottomCards);

            gameData.interaction.clearAwaitingInput();
            gameLogService.append(gameData, GameLog.text(player.getUsername() + " puts "
                    + topCards.size() + " card(s) on top and " + bottomCards.size()
                    + " card(s) on the bottom of their library."));
            log.info("Game {} - {} partitioned {} cards between the top and bottom of their library",
                    gameData.id, player.getUsername(), orderedCards.size());
            inputCompletionService.finish(gameData);
            return;
        }

        if (interaction.toBottom()) {
            for (int i = 0; i < count; i++) {
                deck.add(reorderCards.get(cardOrder.get(i)));
            }
        } else {
            for (int i = 0; i < count; i++) {
                deck.add(i, reorderCards.get(cardOrder.get(i)));
            }
        }

        // Clear awaiting state
        gameData.interaction.clearAwaitingInput();
        boolean reorderedToBottom = interaction.toBottom();

        String logMsg = reorderedToBottom
                ? player.getUsername() + " puts " + count + " cards on the bottom of their library."
                : player.getUsername() + " puts " + count + " cards back on top of their library.";
        gameLogService.append(gameData, GameLog.text(logMsg));
        log.info("Game {} - {} reordered {} {} cards", gameData.id, player.getUsername(), count,
                reorderedToBottom ? "bottom" : "top");

        drawService.resolveDrawCards(gameData, reorderDeckOwnerId, interaction.drawAfterReorder());

        if (reorderedToBottom && !gameData.pendingLibraryBottomReorders.isEmpty()) {
            warpWorldService.beginNextPendingLibraryBottomReorder(gameData);
            return;
        }
        if (reorderedToBottom && gameData.warpWorldOperation.sourceName != null) {
            warpWorldService.finalizePendingWarpWorld(gameData);
        }

        // Resumes the remaining effects on the same spell/ability (e.g. Ponder: "Look at top 3,
        // reorder, you may shuffle, then draw a card.") before auto-passing.
        inputCompletionService.finish(gameData);
    }
}
