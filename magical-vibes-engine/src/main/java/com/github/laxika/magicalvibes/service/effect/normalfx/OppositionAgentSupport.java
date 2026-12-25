package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** What an opposing Opposition Agent does to a search whose cards are all found in one choice. */
@Component
@RequiredArgsConstructor
public class OppositionAgentSupport {

    private final LibrarySearchSupport librarySearchSupport;
    private final PermanentRemovalService permanentRemovalService;
    private final ExileService exileService;
    private final GameLogService gameLogService;

    /**
     * Who chooses what {@code searcherId} finds in every zone of the search {@code begun}: the Agent's controller when
     * there is one and a library is searched ({@code begun} is {@code null} when that was prevented), else themselves.
     */
    public UUID finderOf(GameData gameData, LibrarySearchSupport.BegunSearch begun, UUID searcherId) {
        UUID agentControllerId = begun == null ? null
                : librarySearchSupport.oppositionAgentControllerId(gameData, searcherId);
        return agentControllerId == null ? searcherId : agentControllerId;
    }

    /**
     * When {@code finderId} is an Agent's controller ({@link #finderOf}), exiles every one of the {@code found} cards
     * from where it is, playable by them, so that nothing else happens to them (the Opposition Agent rulings). Returns
     * whether it did; a searcher's own found cards are left alone.
     */
    public boolean exilesFound(GameData gameData, UUID searcherId, UUID finderId, List<Card> found) {
        if (finderId.equals(searcherId)) {
            return false;
        }
        List<Card> library = gameData.playerDecks.get(searcherId);
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(searcherId, List.of());
        String searcherName = gameData.playerIdToName.get(searcherId);
        for (Card card : found) {
            if (graveyard.contains(card)) {
                permanentRemovalService.removeCardFromGraveyardByIdForExile(gameData, card.getId());
            } else {
                library.remove(card);
            }
            exileService.exileCard(gameData, searcherId, card);
            gameData.grantExilePlayPermission(card.getId(), finderId, Duration.PERMANENT);
            gameData.updateExilePlayPermission(card.getId(), granted -> granted.withAnyManaType(true));
            gameLogService.append(gameData, GameLog.textCardText(
                    searcherName + " exiles ", card, " (Opposition Agent)."));
        }
        return true;
    }
}
