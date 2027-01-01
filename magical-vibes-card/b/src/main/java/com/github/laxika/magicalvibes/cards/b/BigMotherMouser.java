package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DoublePlusOneCountersOnTargetCreatureEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import com.github.laxika.magicalvibes.model.amount.CountersOnTriggeringPermanent;

@CardRegistration(set = "TMC", collectorNumber = "37")
@CardRegistration(set = "TMC", collectorNumber = "97")
public class BigMotherMouser extends Card {

    public BigMotherMouser() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(2)));
        addTrigger(Triggers.attacks(), new DoublePlusOneCountersOnTargetCreatureEffect(Subjects.source()));
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Robot", 1, 1, CardSubtype.ROBOT)
                        .withAmount(new CountersOnTriggeringPermanent(CounterType.PLUS_ONE_PLUS_ONE))
                        .withTypes(CardType.ARTIFACT));
    }
}
