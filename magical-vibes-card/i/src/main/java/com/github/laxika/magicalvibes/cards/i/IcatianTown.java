package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "6ED", collectorNumber = "25")
@CardRegistration(set = "5ED", collectorNumber = "38")
@CardRegistration(set = "FEM", collectorNumber = "15")
@CardRegistration(set = "FEM", collectorNumber = "162")
@CardRegistration(set = "ME1", collectorNumber = "18")
public class IcatianTown extends Card {

    public IcatianTown() {
        // Create four 1/1 white Citizen creature tokens.
        addSpellEffect(CreateTokenEffect.creature("Citizen", 1, 1, CardColor.WHITE, CardSubtype.CITIZEN).withAmount(4));
    }
}
