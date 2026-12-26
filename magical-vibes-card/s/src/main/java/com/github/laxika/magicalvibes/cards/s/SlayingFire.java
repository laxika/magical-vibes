package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;

@CardRegistration(set = "ELD", collectorNumber = "143")
@CardRegistration(set = "ELD", collectorNumber = "394")
public class SlayingFire extends Card {

    public SlayingFire() {
        addSpellEffect(new ConditionalReplacementEffect(
                Conditions.spentToCastAtLeast(3, ManaColor.RED),
                DealDamageEffect.toAnyTarget(3),
                DealDamageEffect.toAnyTarget(4)));
    }
}
