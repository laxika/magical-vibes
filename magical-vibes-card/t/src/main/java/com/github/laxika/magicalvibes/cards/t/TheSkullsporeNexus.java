package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.GreatestPowerAmongControlled;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleTargetCreaturePowerEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LCI", collectorNumber = "212")
@CardRegistration(set = "LCI", collectorNumber = "340")
public class TheSkullsporeNexus extends Card {

    public TheSkullsporeNexus() {
        addStaticEffect(new ReduceOwnCastCostEffect(new GreatestPowerAmongControlled()));
        addTrigger(new TriggerCondition(Triggers.nontokenCreatureDies(ObjectRelation.YOU_CONTROL)),
                TriggerOptions.ONE_OR_MORE,
                CreateTokenEffect.creature("Fungus Dinosaur", new EventValue(), CardColor.GREEN,
                        CardSubtype.FUNGUS, CardSubtype.DINOSAUR));
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(new DoubleTargetCreaturePowerEffect(new Fixed(1))),
                "{2}, {T}: Double target creature's power until end of turn."
        ));
    }
}
