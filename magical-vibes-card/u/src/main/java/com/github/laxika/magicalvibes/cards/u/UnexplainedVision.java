package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;

@CardRegistration(set = "ELD", collectorNumber = "70")
public class UnexplainedVision extends Card {

    public UnexplainedVision() {
        addSpellEffect(new DrawCardEffect(3));
        addSpellEffect(new ConditionalEffect(
                Conditions.spentToCastAtLeast(3, ManaColor.BLUE), new ScryEffect(3)));
    }
}
