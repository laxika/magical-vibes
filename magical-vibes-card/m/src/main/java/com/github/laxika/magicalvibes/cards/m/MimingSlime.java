package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.GreatestPowerAmongControlled;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "GTC", collectorNumber = "126")
@CardRegistration(set = "GK2", collectorNumber = "113")
@CardRegistration(set = "UMA", collectorNumber = "173")
@CardRegistration(set = "PIO", collectorNumber = "382")
public class MimingSlime extends Card {

    public MimingSlime() {
        // Create an X/X green Ooze creature token, where X is the greatest power among creatures you control.
        addSpellEffect(
                CreateTokenEffect.creature("Ooze", new GreatestPowerAmongControlled(), CardColor.GREEN,
                        CardSubtype.OOZE));
    }
}
