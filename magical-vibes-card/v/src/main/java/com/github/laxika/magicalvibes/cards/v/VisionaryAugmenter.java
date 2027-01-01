package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "KLD", collectorNumber = "34")
@CardRegistration(set = "KLR", collectorNumber = "36")
public class VisionaryAugmenter extends Card {

    public VisionaryAugmenter() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, 2),
                "Put two +1/+1 counters on Visionary Augmenter?",
                CreateTokenEffect.colorlessCreature("Servo", 1, 1, CardSubtype.SERVO).withAmount(2)
                        .withTypes(CardType.ARTIFACT)));
    }
}
