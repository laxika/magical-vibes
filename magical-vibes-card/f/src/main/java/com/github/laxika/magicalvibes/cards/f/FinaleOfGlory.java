package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "WAR", collectorNumber = "12")
@CardRegistration(set = "ONC", collectorNumber = "67")
public class FinaleOfGlory extends Card {

    public FinaleOfGlory() {
        addSpellEffect(CreateTokenEffect.creature("Soldier", 2, 2, CardColor.WHITE, CardSubtype.SOLDIER)
                .withAmount(new XValue()).withKeywords(Keyword.VIGILANCE));
        addSpellEffect(new ConditionalEffect(
                Conditions.xAtLeast(10),
                CreateTokenEffect.creature("Angel", 4, 4, CardColor.WHITE, CardSubtype.ANGEL).withAmount(new XValue())
                        .withKeywords(Keyword.FLYING, Keyword.VIGILANCE)));
    }
}
