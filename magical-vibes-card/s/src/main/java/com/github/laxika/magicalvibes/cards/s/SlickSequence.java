package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "OTJ", collectorNumber = "233")
public class SlickSequence extends Card {

    public SlickSequence() {
        addSpellEffect(DealDamageEffect.toAnyTarget(2));
        addSpellEffect(new ConditionalEffect(
                Conditions.castAnotherSpellThisTurn(),
                new DrawCardEffect()));
    }
}
