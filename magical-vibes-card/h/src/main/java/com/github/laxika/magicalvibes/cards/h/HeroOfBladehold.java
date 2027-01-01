package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MBS", collectorNumber = "8")
@CardRegistration(set = "MOC", collectorNumber = "188")
@CardRegistration(set = "TDC", collectorNumber = "119")
public class HeroOfBladehold extends Card {

    public HeroOfBladehold() {
        addTrigger(Triggers.attacks(), CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER)
                .withAmount(2).tappedAndAttacking());
    }
}
