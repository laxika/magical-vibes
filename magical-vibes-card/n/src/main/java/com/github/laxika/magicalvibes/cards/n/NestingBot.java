package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.MaxSpeed;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DFT", collectorNumber = "22")
public class NestingBot extends Card {

    public NestingBot() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Servo", 1, 1, CardSubtype.SERVO).withTypes(CardType.ARTIFACT));
        addStaticEffect(new ConditionalEffect(new MaxSpeed(),
                new StaticBoostEffect(1, 0, Subjects.source())));
    }
}
