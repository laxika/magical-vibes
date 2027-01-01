package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ForetellCast;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.NontokenCreatureDeathsThisTurn;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "KHM", collectorNumber = "107")
@CardRegistration(set = "KHM", collectorNumber = "354")
public class RiseOfTheDreadMarn extends Card {

    public RiseOfTheDreadMarn() {
        addSpellEffect(
                CreateTokenEffect.creature("Zombie Berserker", 2, 2, CardColor.BLACK,
                        CardSubtype.ZOMBIE, CardSubtype.BERSERKER)
                        .withAmount(new NontokenCreatureDeathsThisTurn(CountScope.ANY_PLAYER)));
        addCastingOption(new ForetellCast("{B}"));
    }
}
