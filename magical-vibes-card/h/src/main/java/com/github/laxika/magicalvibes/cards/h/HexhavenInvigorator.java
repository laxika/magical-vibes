package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "106")
public class HexhavenInvigorator extends Card {

    public HexhavenInvigorator() {
        // Whenever this creature is dealt damage, you may search your library for up to that many
        // land cards, put them onto the battlefield tapped, then shuffle.
        addTrigger(Triggers.dealtDamage(), new MayEffect(
                new SearchLibraryEffect(new EventValue(), new CardTypePredicate(CardType.LAND),
                        LibrarySearchDestination.BATTLEFIELD_TAPPED),
                "Search your library for up to that many land cards?"));
    }
}
