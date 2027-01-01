package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsRepeatIfLastNonlandCreateTokensEffect;

@CardRegistration(set = "SOK", collectorNumber = "110")
public class RallyTheHorde extends Card {

    public RallyTheHorde() {
        addSpellEffect(new ExileTopCardsRepeatIfLastNonlandCreateTokensEffect(
                3,
                CreateTokenEffect.creature("Warrior", 1, 1, CardColor.RED, CardSubtype.WARRIOR)));
    }
}
