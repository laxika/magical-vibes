package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.AddOneOfEachManaTypeProducedByLandEffect;
import com.github.laxika.magicalvibes.model.effect.AddOnePlusOneCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MultiplyTokenCreationEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "OPC2", collectorNumber = "33")
@CardRegistration(set = "OPCA", collectorNumber = "69")
@CardRegistration(set = "MOC", collectorNumber = "156")
public class SelesnyaLoftGardens extends Card {

    public SelesnyaLoftGardens() {
        addStaticEffect(new MultiplyTokenCreationEffect(2));
        addStaticEffect(AddOnePlusOneCountersEffect.twice(CounterType.ANY, AddOnePlusOneCountersEffect.anyPermanent())
                .byAnEffect());
        addTrigger(Triggers.chaosEnsues(),
                GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                        new AddOneOfEachManaTypeProducedByLandEffect()));
    }
}
