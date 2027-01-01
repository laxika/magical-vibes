package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "AER", collectorNumber = "87")
@CardRegistration(set = "KLR", collectorNumber = "133")
@CardRegistration(set = "LCC", collectorNumber = "227")
@CardRegistration(set = "DMC", collectorNumber = "123")
public class KariZevSkyshipRaider extends Card {

    public KariZevSkyshipRaider() {
        addTrigger(Triggers.attacks(), CreateTokenEffect.creature("Ragavan", 2, 1, CardColor.RED, CardSubtype.MONKEY)
                .legendary().tappedAndAttacking().exiledAtEndOfCombat());
    }
}
