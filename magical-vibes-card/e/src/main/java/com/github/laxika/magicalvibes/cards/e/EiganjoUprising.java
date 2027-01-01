package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;


@CardRegistration(set = "NEO", collectorNumber = "217")
public class EiganjoUprising extends Card {

    public EiganjoUprising() {
        addSpellEffect(CreateTokenEffect.creature("Samurai", 2, 2, CardColor.WHITE, CardSubtype.SAMURAI)
                .withAmount(new XValue()).withKeywords(Keyword.VIGILANCE)
                .gainingUntilEndOfTurn(Keyword.MENACE, Keyword.HASTE));
        addSpellEffect(CreateTokenEffect.creature("Samurai", 2, 2, CardColor.WHITE, CardSubtype.SAMURAI)
                .withAmount(new Sum(new XValue(), new Fixed(-1))).withKeywords(Keyword.VIGILANCE)
                .forController(Subjects.eachOpponent()));
    }
}
