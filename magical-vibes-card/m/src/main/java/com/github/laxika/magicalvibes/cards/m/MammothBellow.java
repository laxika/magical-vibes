package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.HarmonizeCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "TDM", collectorNumber = "205")
public class MammothBellow extends Card {

    public MammothBellow() {
        addSpellEffect(CreateTokenEffect.creature("Elephant", 5, 5, CardColor.GREEN, CardSubtype.ELEPHANT));
        addCastingOption(new HarmonizeCast("{5}{G}{U}{R}"));
    }
}
