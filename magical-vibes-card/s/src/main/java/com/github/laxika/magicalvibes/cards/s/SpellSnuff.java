package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "MH1", collectorNumber = "70")
public class SpellSnuff extends Card {

    public SpellSnuff() {
        addSpellEffect(new CounterSpellEffect());
        addSpellEffect(new ConditionalEffect(Conditions.lifeAtMost(5), new DrawCardEffect(1)));
    }
}
