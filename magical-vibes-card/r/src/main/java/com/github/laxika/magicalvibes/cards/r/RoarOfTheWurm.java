package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "ODY", collectorNumber = "266")
@CardRegistration(set = "EMA", collectorNumber = "182")
@CardRegistration(set = "VMA", collectorNumber = "228")
@CardRegistration(set = "DDS", collectorNumber = "49")
@CardRegistration(set = "HA3", collectorNumber = "22")
public class RoarOfTheWurm extends Card {

    public RoarOfTheWurm() {
        addSpellEffect(CreateTokenEffect.creature("Wurm", 6, 6, CardColor.GREEN, CardSubtype.WURM));
        addCastingOption(new FlashbackCast("{3}{G}"));
    }
}
