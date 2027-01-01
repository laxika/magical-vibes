package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "USG", collectorNumber = "192")
@CardRegistration(set = "ATH", collectorNumber = "37")
@CardRegistration(set = "HOP", collectorNumber = "56")
public class GoblinOffensive extends Card {

    public GoblinOffensive() {
        addSpellEffect(CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN)
                .withAmount(new XValue()));
    }
}
