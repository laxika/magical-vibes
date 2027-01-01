package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.NoncreaturePermanentDestroyedByOpponentThisTurn;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "ZEN", collectorNumber = "160")
@CardRegistration(set = "CMD", collectorNumber = "146")
@CardRegistration(set = "C15", collectorNumber = "180")
public class CobraTrap extends Card {

    public CobraTrap() {
        addCastingOption(new AlternateHandCast(
                "{G}",
                new NoncreaturePermanentDestroyedByOpponentThisTurn(),
                false));
        addSpellEffect(CreateTokenEffect.creature("Snake", 1, 1, CardColor.GREEN, CardSubtype.SNAKE).withAmount(4));
    }
}
