package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "61")
public class RankRat extends Card {

    public RankRat() {
        // When this creature enters, each opponent discards a card.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new DiscardEffect(1, Subjects.eachOpponent()));
    }
}
