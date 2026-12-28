package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MKM", collectorNumber = "38")
public class AgencyOutfitter extends Card {

    public AgencyOutfitter() {
        // When this creature enters, you may search your graveyard, hand, and/or library for a card
        // named Magnifying Glass and/or a card named Thinking Cap and put them onto the battlefield.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                new SearchLibraryEffect(new CardNamedPredicate("Magnifying Glass"),
                        LibrarySearchDestination.BATTLEFIELD).andFor(new CardNamedPredicate("Thinking Cap"))
                        .andOrIn(Zone.GRAVEYARD, Zone.HAND),
                "Search your graveyard, hand, and/or library for a card named Magnifying Glass and/or "
                        + "a card named Thinking Cap?"));
    }
}
