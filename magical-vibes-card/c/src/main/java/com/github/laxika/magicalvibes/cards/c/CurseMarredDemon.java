package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "79")
public class CurseMarredDemon extends Card {

    public CurseMarredDemon() {
        // When this creature enters, search your library for a card, put it into your hand, shuffle,
        // then discard a card at random.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new SearchLibraryEffect(),
                new DiscardEffect(1, Subjects.you(), true));
    }
}
