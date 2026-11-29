package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryAndGraveyardForCardsToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

@CardRegistration(set = "KLD", collectorNumber = "273")
public class VerdantCrescendo extends Card {

    public VerdantCrescendo() {
        // Two searches of the library before one "then shuffle" are one search (CR 701.23h): the land part begins it
        // without shuffling; the Nissa part continues it, recording no second search, and shuffles.
        addSpellEffect(new SearchLibraryEffect(
                CardPredicateUtils.basicLand(), LibrarySearchDestination.BATTLEFIELD_TAPPED)
                .withoutShuffle());
        addSpellEffect(SearchLibraryAndGraveyardForCardsToHandEffect.named("Nissa, Nature's Artisan")
                .asContinuationOfPreviousSearch());
    }
}
