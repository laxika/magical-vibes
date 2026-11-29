package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchTargetPlayerLibraryForNamedCardToHandEffect;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Resolves a target player's optional search of their own library for a named card, the "partner with" trigger (CR
 * 702.124j: "target player may search their library for a card named [name], reveal it, put it into their hand, then
 * shuffle"). The player has chosen to search by the time this resolves; the search is recorded whether or not the card
 * is found, and a prevented "may search" is not shuffled (the Leonin Arbiter rulings).
 */
@Component
@RequiredArgsConstructor
public class SearchTargetPlayerLibraryForNamedCardToHandEffectHandler implements NormalEffectHandlerBean {

    private final LibrarySearchSupport librarySearchSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SearchTargetPlayerLibraryForNamedCardToHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID targetPlayerId = entry.getTargetId();
        if (targetPlayerId == null || !gameData.playerIds.contains(targetPlayerId)) {
            return;
        }

        SearchTargetPlayerLibraryForNamedCardToHandEffect search =
                (SearchTargetPlayerLibraryForNamedCardToHandEffect) effect;
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, targetPlayerId, false);
        if (begun == null) {
            return;
        }
        librarySearchSupport.startSingleSearchToHandPicks(gameData, begun,
                LibrarySearchFollowUp.namedToHandPicks(List.of(search.cardName())));
    }
}
