package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "RAV", collectorNumber = "198")
public class CongregationAtDawn extends Card {

    public CongregationAtDawn() {
        addSpellEffect(new SearchLibraryEffect(new Fixed(3), new CardTypePredicate(CardType.CREATURE),
                LibrarySearchDestination.TOP_OF_LIBRARY));
    }
}
