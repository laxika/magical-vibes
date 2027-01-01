package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ForetellCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.CastForForetellCost;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "KHM", collectorNumber = "33")
@CardRegistration(set = "KHM", collectorNumber = "294")
public class StarnheimUnleashed extends Card {

    public StarnheimUnleashed() {
        addSpellEffect(new ConditionalReplacementEffect(
                new CastForForetellCost(),
                angelWarriors(1),
                angelWarriors(new XValue())
        ));
        addCastingOption(new ForetellCast("{X}{X}{W}"));
    }

    private static CreateTokenEffect angelWarriors(int amount) {
        return CreateTokenEffect.creature("Angel Warrior", 4, 4, CardColor.WHITE,
                CardSubtype.ANGEL, CardSubtype.WARRIOR)
                .withAmount(amount).withKeywords(Keyword.FLYING, Keyword.VIGILANCE);
    }

    private static CreateTokenEffect angelWarriors(XValue amount) {
        return CreateTokenEffect.creature("Angel Warrior", 4, 4, CardColor.WHITE,
                CardSubtype.ANGEL, CardSubtype.WARRIOR)
                .withAmount(amount).withKeywords(Keyword.FLYING, Keyword.VIGILANCE);
    }
}
