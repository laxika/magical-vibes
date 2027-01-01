package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CreatureDeathsThisTurn;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "C14", collectorNumber = "30")
public class SpoilsOfBlood extends Card {

    public SpoilsOfBlood() {
        addSpellEffect(
                CreateTokenEffect.creature("Horror", new CreatureDeathsThisTurn(CountScope.ANY_PLAYER), CardColor.BLACK,
                        CardSubtype.HORROR));
    }
}
