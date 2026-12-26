package com.github.laxika.magicalvibes.service.library;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibraryBottomReorderRequest;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Has each player who puts two or more cards on the bottom of a library in an order of their choice (CR 401.4) order
 * them, one question at a time ({@link GameData#pendingLibraryBottomReorders}).
 */
@Component
@RequiredArgsConstructor
public class LibraryBottomOrderService {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    /** Asks the next waiting order; a lone card goes on the bottom unasked. Does nothing when none waits. */
    public void beginNextPendingLibraryBottomReorder(GameData gameData) {
        LibraryBottomReorderRequest request = gameData.pendingLibraryBottomReorders.pollFirst();
        if (request == null) {
            return;
        }

        UUID playerId = request.playerId();
        List<Card> cards = request.cards();
        if (cards == null || cards.size() <= 1) {
            if (cards != null && cards.size() == 1) {
                gameData.playerDecks.get(playerId).add(cards.getFirst());
            }
            beginNextPendingLibraryBottomReorder(gameData);
            return;
        }

        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(
                playerId, cards, true, playerId,
                "Put these cards on the bottom of your library in any order (first chosen will be closest to the top)."));

        String logMsg = gameData.playerIdToName.get(playerId) + " orders cards for the bottom of their library.";
        gameLogService.append(gameData, GameLog.text(logMsg));
    }
}
