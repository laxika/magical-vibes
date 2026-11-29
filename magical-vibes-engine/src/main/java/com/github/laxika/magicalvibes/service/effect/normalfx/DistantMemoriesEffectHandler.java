package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DistantMemoriesEffect;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves Distant Memories: "Search your library for a card, exile it, then shuffle. Any opponent may have you put
 * that card into your hand. If no player does, you draw three cards." An empty library is still searched (recorded,
 * shuffled); a prevented search still shuffles once. With nothing exiled the controller draws three.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DistantMemoriesEffectHandler implements NormalEffectHandlerBean {

    private final DrawService drawService;
    private final GameLogService gameLogService;
    private final LibrarySearchSupport librarySearchSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DistantMemoriesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        doResolve(gameData, entry);
    }

    private void doResolve(GameData gameData, StackEntry entry) {
        UUID controllerId = entry.getControllerId();
        String playerName = gameData.playerIdToName.get(controllerId);
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) {
            gameLogService.append(gameData, GameLog.text(
                    playerName + " can't search their library, shuffles, and draws three cards."));
            drawThree(gameData, controllerId);
            return;
        }

        List<Card> allCards = new ArrayList<>(begun.searchableCards(gameData));
        if (allCards.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, playerName
                    + " finds no card in their library because it is empty, shuffles, and draws three cards.");
            drawThree(gameData, controllerId);
            return;
        }

        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun, LibrarySearchParams.builder(controllerId, allCards)
                .destination(LibrarySearchDestination.EXILE)
                .followUp(LibrarySearchFollowUp.opponentExile(
                        new com.github.laxika.magicalvibes.model.PendingOpponentExileChoice(controllerId, 3)))
                .build(), "Search your library for a card to exile.", false);

        log.info("Game {} - {} searching library for Distant Memories ({} cards in library)", gameData.id, playerName, allCards.size());
    }

    /** No card was exiled, so no player can have it put into the hand: "If no player does, you draw three cards." */
    private void drawThree(GameData gameData, UUID controllerId) {
        for (int i = 0; i < 3; i++) {
            drawService.resolveDrawCard(gameData, controllerId);
        }
    }
}
