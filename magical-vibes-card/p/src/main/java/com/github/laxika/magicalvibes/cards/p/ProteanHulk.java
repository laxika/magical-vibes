package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DIS", collectorNumber = "90")
@CardRegistration(set = "TD2", collectorNumber = "65")
@CardRegistration(set = "GK2", collectorNumber = "83")
@CardRegistration(set = "A25", collectorNumber = "185")
@CardRegistration(set = "SLD", collectorNumber = "319")
@CardRegistration(set = "RVR", collectorNumber = "153")
public class ProteanHulk extends Card {

    public ProteanHulk() {
        addTrigger(Triggers.dies(ObjectRelation.THIS), new SearchLibraryEffect(
                new CardsInLibrary(CountScope.CONTROLLER), new CardTypePredicate(CardType.CREATURE),
                LibrarySearchDestination.BATTLEFIELD).withTotalManaValueAtMost(6));
    }
}
