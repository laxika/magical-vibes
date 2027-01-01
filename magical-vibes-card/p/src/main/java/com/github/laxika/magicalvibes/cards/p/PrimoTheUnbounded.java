package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerEqualsPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOC", collectorNumber = "6")
public class PrimoTheUnbounded extends Card {

    public PrimoTheUnbounded() {
        // Primo enters with twice X +1/+1 counters on it.
        addStaticEffect(new EnterWithCountersEffect(
                CounterType.PLUS_ONE_PLUS_ONE, new Scaled(new XValue(), 2)));

        // Whenever one or more creatures you control with base power 0 deal combat damage to a
        // player, create a Fractal token and put counters on it equal to the damage dealt.
        addTrigger(Triggers.creaturesYouControlDealCombatDamageToPlayer()
                        .withFilter(new PermanentBasePowerEqualsPredicate(0)),
                CreateTokenEffect.creature("Fractal", 0, 0, List.of(CardColor.GREEN, CardColor.BLUE), CardSubtype.FRACTAL),
                new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE,
                        new EventValue()));
    }
}
