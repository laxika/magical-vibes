package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;

@CardRegistration(set = "ODY", collectorNumber = "221")
public class ShowerOfCoals extends Card {

    public ShowerOfCoals() {
        Condition threshold = Conditions.cardsInGraveyardAtLeast(7);

        target(0, 3)
                .addSpellEffect(new ConditionalEffect(
                        new NotCondition(threshold), DealDamageEffect.toEachTarget(new Fixed(2))))
                .addSpellEffect(new ConditionalEffect(
                        threshold, DealDamageEffect.toEachTarget(new Fixed(4))));
    }
}
