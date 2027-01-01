package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "ISD", collectorNumber = "87")
@CardRegistration(set = "C13", collectorNumber = "69")
@CardRegistration(set = "NCC", collectorNumber = "242")
@CardRegistration(set = "MIC", collectorNumber = "106")
@CardRegistration(set = "C18", collectorNumber = "113")
@CardRegistration(set = "C16", collectorNumber = "105")
@CardRegistration(set = "SCD", collectorNumber = "68")
@CardRegistration(set = "FDC", collectorNumber = "85")
public class ArmyOfTheDamned extends Card {

    public ArmyOfTheDamned() {
        addSpellEffect(CreateTokenEffect.creature("Zombie", 2, 2, CardColor.BLACK, CardSubtype.ZOMBIE).withAmount(13)
                .tapped());
        addCastingOption(new FlashbackCast("{7}{B}{B}{B}"));
    }
}
