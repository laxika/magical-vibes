package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Puts cards a player has chosen, already taken from where they were, on top of their library in any order. */
@Component
@RequiredArgsConstructor
public class PutOnLibraryTopSupport {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    /**
     * Puts {@code cards} on top of {@code playerId}'s library, asking them for the order of two or more. Only
     * {@code revealed} cards are named to the others.
     */
    public Epilogue putOnTop(GameData gameData, UUID playerId, List<Card> cards, boolean revealed) {
        String playerName = gameData.playerIdToName.get(playerId);
        if (cards.size() > 1) {
            gameLogService.append(gameData, GameLog.text(playerName + " puts " + cards.size()
                    + " cards on top of their library in an order they choose."));
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(playerId, new ArrayList<>(cards), false,
                    playerId, "Put these cards on top of your library in any order (top to bottom)."));
            return Epilogue.NEXT_PROMPT;
        }
        if (cards.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(playerName + " puts no cards on top of their library."));
            return Epilogue.FINISH;
        }
        Card card = cards.getFirst();
        gameData.playerDecks.get(playerId).addFirst(card);
        gameLogService.append(gameData, revealed
                ? GameLog.textCardText(playerName + " puts ", card, " on top of their library.")
                : GameLog.text(playerName + " puts a card on top of their library."));
        return Epilogue.FINISH;
    }
}
