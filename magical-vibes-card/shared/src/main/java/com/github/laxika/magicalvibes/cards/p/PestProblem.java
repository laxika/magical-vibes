package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

public class PestProblem extends Card {

    public PestProblem() {
        addSpellEffect(CreateTokenEffect.creature("Rat", 1, 1, CardColor.BLACK, CardSubtype.RAT).withAmount(2)
                .withAbilities(List.of(StaticAbility.of(new CantBlockEffect()))));
    }
}
