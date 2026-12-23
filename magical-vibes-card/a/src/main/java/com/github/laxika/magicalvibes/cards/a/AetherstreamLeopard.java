package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.EnergyCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "AER", collectorNumber = "103")
public class AetherstreamLeopard extends Card {

    public AetherstreamLeopard() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EnergyCountersEffect(1));

        addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPay(new PayEnergyCost(1),
                BoostEffect.self(2, 0))
                .withPrompt("Pay {E} to give Aetherstream Leopard +2/+0 until end of turn?"));
    }
}
