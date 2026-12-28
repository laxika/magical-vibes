package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "BOK", collectorNumber = "58")
public class TomorrowAzamisFamiliar extends Card {

    public TomorrowAzamisFamiliar() {
        addStaticEffect(DrawReplacementEffect.instead(
                LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(3))));
    }
}
