package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ManaValueBound;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "RTR", collectorNumber = "162")
@CardRegistration(set = "DDS", collectorNumber = "21")
@CardRegistration(set = "C15", collectorNumber = "218")
public class FiremindsForesight extends Card {

    public FiremindsForesight() {
        // Each card is put into the hand before the process is repeated; all of it is one search (CR 701.23h).
        addSpellEffect(searchForInstant(3).withoutShuffle());
        addSpellEffect(searchForInstant(2).asContinuationOfPreviousSearch().withoutShuffle());
        addSpellEffect(searchForInstant(1).asContinuationOfPreviousSearch());
    }

    private static SearchLibraryEffect searchForInstant(int manaValue) {
        return new SearchLibraryEffect(new CardTypePredicate(CardType.INSTANT), LibrarySearchDestination.HAND,
                new ManaValueBound(new Fixed(manaValue), true, 0));
    }
}
