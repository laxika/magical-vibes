package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ForetellCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "KHM", collectorNumber = "134")
public class DwarvenReinforcements extends Card {

    public DwarvenReinforcements() {
        addSpellEffect(
                CreateTokenEffect.creature("Dwarf Berserker", 2, 1, CardColor.RED,
                        CardSubtype.DWARF, CardSubtype.BERSERKER)
                        .withAmount(2));
        addCastingOption(new ForetellCast("{1}{R}"));
    }
}
