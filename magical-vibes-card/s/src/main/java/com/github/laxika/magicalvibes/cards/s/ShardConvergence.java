package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "CON", collectorNumber = "91")
public class ShardConvergence extends Card {

    public ShardConvergence() {
        addSpellEffect(new SearchLibraryEffect(new CardSubtypePredicate(CardSubtype.PLAINS)).andFor(
                new CardSubtypePredicate(CardSubtype.ISLAND),
                new CardSubtypePredicate(CardSubtype.SWAMP),
                new CardSubtypePredicate(CardSubtype.MOUNTAIN)));
    }
}
