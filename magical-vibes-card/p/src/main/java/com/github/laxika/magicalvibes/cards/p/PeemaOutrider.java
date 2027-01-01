package com.github.laxika.magicalvibes.cards.p;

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


@CardRegistration(set = "KLD", collectorNumber = "166")
@CardRegistration(set = "KLR", collectorNumber = "176")
public class PeemaOutrider extends Card {

    public PeemaOutrider() {
        // Fabricate 1 (CR 702.123a): the choice is made as the trigger resolves.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                "Put a +1/+1 counter on Peema Outrider?",
                CreateTokenEffect.colorlessCreature("Servo", 1, 1, CardSubtype.SERVO).withTypes(CardType.ARTIFACT)));
    }
}
