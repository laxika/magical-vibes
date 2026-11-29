package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryForCardsToExileFaceDownPileEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * When this enters: the controller searches their library for N cards, exiles them face down as
 * a pile tracked "with" the source permanent, shuffles that pile, then shuffles their library. The
 * repeated pick, the exile, and both shuffles are driven by
 * {@code LibraryChoiceHandlerService} via {@link LibrarySearchDestination#EXILE_FACE_DOWN_PILE}.
 * Used by Mangara's Tome.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SearchLibraryForCardsToExileFaceDownPileEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final LibrarySearchSupport librarySearchSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SearchLibraryForCardsToExileFaceDownPileEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        int count = ((SearchLibraryForCardsToExileFaceDownPileEffect) effect).count();
        UUID controllerId = entry.getControllerId();

        UUID sourcePermanentId = resolveSourcePermanentId(gameData, entry, controllerId);
        if (sourcePermanentId == null) {
            log.info("Game {} - Source permanent no longer on battlefield, search-to-pile fizzles", gameData.id);
            return;
        }

        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) return;

        List<Card> deck = gameData.playerDecks.get(controllerId);
        String playerName = gameData.playerIdToName.get(controllerId);
        if (deck == null || deck.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true,
                    playerName + " searches their library but it is empty. Library is shuffled.");
            return;
        }

        List<Card> searchable = begun.searchableCards(gameData);
        int picks = Math.min(count, searchable.size());
        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun,
                LibrarySearchParams.builder(controllerId, new ArrayList<>(searchable))
                        .remainingCount(picks)
                        .canFailToFind(false)
                        .destination(LibrarySearchDestination.EXILE_FACE_DOWN_PILE)
                        .sourcePermanentId(sourcePermanentId)
                        .build(),
                "Search your library for a card to exile in the face-down pile (" + picks + " remaining).", false);

        log.info("Game {} - {} searches library for {} cards to exile in a face-down pile",
                gameData.id, playerName, picks);
    }

    private UUID resolveSourcePermanentId(GameData gameData, StackEntry entry, UUID controllerId) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId != null) {
            return sourcePermanentId;
        }
        List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
        if (bf != null) {
            for (Permanent p : bf) {
                if (p.getCard().getId().equals(entry.getCard().getId())) {
                    return p.getId();
                }
            }
        }
        return null;
    }
}
