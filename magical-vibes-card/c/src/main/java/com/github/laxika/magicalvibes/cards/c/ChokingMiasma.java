package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;


@CardRegistration(set = "DMU", collectorNumber = "86")
public class ChokingMiasma extends Card {

    public ChokingMiasma() {
        addStaticEffect(new KickerEffect("{G}"));
        addSpellEffect(new ConditionalEffect(
                new Kicked(),
                PutCountersEffect.onOneYouControl(CounterType.PLUS_ONE_PLUS_ONE, 1,
                        new PermanentIsCreaturePredicate(), "a creature you control")));
        addSpellEffect(BoostEffect.allCreatures(-2, -2));
    }
}
