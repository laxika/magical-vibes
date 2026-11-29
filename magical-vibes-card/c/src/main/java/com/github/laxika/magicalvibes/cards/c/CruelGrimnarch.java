package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.amount.PlayerCount;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ONE", collectorNumber = "88")
public class CruelGrimnarch extends Card {

    public CruelGrimnarch() {
        // When this creature enters, each opponent discards a card. For each opponent who can't,
        // you gain 4 life.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new DiscardEffect(1, Subjects.eachOpponent()),
                new GainLifeEffect(new Scaled(new PlayerCount(
                        Subjects.except(Subjects.eachOpponent(), Subjects.playersThisWay(StepKind.DISCARD))), 4)));
    }
}
