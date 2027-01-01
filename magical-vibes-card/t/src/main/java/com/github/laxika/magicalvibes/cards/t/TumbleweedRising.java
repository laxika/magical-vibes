package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.GreatestPowerAmongControlled;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "OTJ", collectorNumber = "187")
public class TumbleweedRising extends Card {

    public TumbleweedRising() {
        addCastingOption(new AlternateHandCast("{2}{G}"));
        addSpellEffect(
                CreateTokenEffect.creature("Elemental", new GreatestPowerAmongControlled(), CardColor.GREEN,
                        CardSubtype.ELEMENTAL));
    }
}
