package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "FRA", collectorNumber = "14")
public class LoyalTutor extends Card {

    public LoyalTutor() {
        addSpellEffect(new SearchLibraryEffect(
                new CardTypePredicate(CardType.PLANESWALKER),
                LibrarySearchDestination.TOP_OF_LIBRARY));
    }
}
