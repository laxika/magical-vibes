package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "RTR", collectorNumber = "175")
@CardRegistration(set = "PIO", collectorNumber = "390")
public class JaradsOrders extends Card {

    public JaradsOrders() {
        // Search your library for up to two creature cards and reveal them. Put one into your
        // hand and the other into your graveyard. Then shuffle.
        addSpellEffect(new SearchLibraryEffect(new Fixed(2), new CardTypePredicate(CardType.CREATURE),
                LibrarySearchDestination.HAND).withOthersTo(LibrarySearchDestination.GRAVEYARD));
    }
}
