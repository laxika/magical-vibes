package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EnergyCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "KLD", collectorNumber = "66")
@CardRegistration(set = "KLR", collectorNumber = "69")
public class ThrivingTurtle extends Card {

    public ThrivingTurtle() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EnergyCountersEffect(2));

        addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPay(new PayEnergyCost(2),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE))
                .withPrompt("Pay {E}{E} to put a +1/+1 counter on Thriving Turtle?"));
    }
}
