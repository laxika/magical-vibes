package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSK", collectorNumber = "96")
public class FanaticOfTheHarrowing extends Card {

    public FanaticOfTheHarrowing() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new DiscardEffect(1, Subjects.eachPlayer()),
                new ConditionalEffect(HappenedThisWay.toAPlayer(StepKind.DISCARD, PlayerRelation.SELF),
                        new DrawCardEffect(1)));
    }
}
