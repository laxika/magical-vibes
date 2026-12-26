package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.PlayersMeeting;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "C15", collectorNumber = "6")
@CardRegistration(set = "C21", collectorNumber = "98")
@CardRegistration(set = "C17", collectorNumber = "68")
@CardRegistration(set = "CM2", collectorNumber = "32")
public class OreskosExplorer extends Card {

    public OreskosExplorer() {
        // When this creature enters, search your library for up to X Plains cards, where X is the
        // number of players who control more lands than you. Reveal those cards, put them into your
        // hand, then shuffle.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new SearchLibraryEffect(new PlayersMeeting(Conditions.anOpponentHasMore(PermanentCount.landsYouControl())),
                        new CardSubtypePredicate(CardSubtype.PLAINS), LibrarySearchDestination.HAND));
    }
}
