package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryForOneCardOfEachSubtypeEffect;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link SearchLibraryForOneCardOfEachSubtypeEffect}. Either way the whole effect is one
 * search, recorded once even when the library is empty. A to-hand search (Gem of Becoming) is driven
 * through the shared {@link LibrarySearchSupport#startSingleSearchToHandPicks} descriptor queue so that
 * each subtype is a separate revealed pick and the library is shuffled once after the last subtype.
 * A battlefield search (Gaea's Balance) is one search through
 * {@link LibrarySearchSupport#startSubtypeToBattlefieldPicks}: the chosen cards enter the battlefield
 * together after the last pick. A colour search to hand (Conflux) uses the same descriptor queue; one to a graveyard
 * (Lotuslight Dancers) is one search through {@link LibrarySearchSupport#startColorPicks}. A search for a card of each
 * quality (Firemind's Foresight) uses the same descriptor queue as the colour and subtype hand searches, each pick a
 * card the quality's filter matches.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SearchLibraryForOneCardOfEachSubtypeEffectHandler implements NormalEffectHandlerBean {

    private final LibrarySearchSupport librarySearchSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SearchLibraryForOneCardOfEachSubtypeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        SearchLibraryForOneCardOfEachSubtypeEffect searchEffect =
                (SearchLibraryForOneCardOfEachSubtypeEffect) effect;
        UUID controllerId = entry.getControllerId();
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) return;

        if (!searchEffect.each().isEmpty()) {
            librarySearchSupport.startSingleSearchToHandPicks(gameData, begun,
                    LibrarySearchFollowUp.toHandPicks(searchEffect.each().stream()
                            .map(each -> LibrarySearchFollowUp.ToHandPick.of(each.filter(), each.label())).toList()));
            return;
        }
        if (!searchEffect.colors().isEmpty()) {
            if (searchEffect.destination() == LibrarySearchDestination.HAND) {
                librarySearchSupport.startSingleSearchToHandPicks(gameData, begun,
                        LibrarySearchFollowUp.colorToHandPicks(searchEffect.colors()));
            } else {
                librarySearchSupport.startColorPicks(gameData, begun, searchEffect.colors(),
                        searchEffect.destination());
            }
            return;
        }
        if (searchEffect.destination() != LibrarySearchDestination.HAND) {
            librarySearchSupport.startSubtypeToBattlefieldPicks(gameData, begun,
                    searchEffect.subtypes(), searchEffect.requiredType(), searchEffect.destination());
            return;
        }

        librarySearchSupport.startSingleSearchToHandPicks(gameData, begun,
                LibrarySearchFollowUp.subtypeToHandPicks(searchEffect.subtypes(), searchEffect.basicOnly()));
    }
}
