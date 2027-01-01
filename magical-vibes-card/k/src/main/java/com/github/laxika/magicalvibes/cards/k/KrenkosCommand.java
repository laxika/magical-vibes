package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "M13", collectorNumber = "139")
@CardRegistration(set = "DDN", collectorNumber = "25")
@CardRegistration(set = "DDT", collectorNumber = "53")
@CardRegistration(set = "RVR", collectorNumber = "115")
public class KrenkosCommand extends Card {

    public KrenkosCommand() {
        // Create two 1/1 red Goblin creature tokens.
        addSpellEffect(CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN).withAmount(2));
    }
}
