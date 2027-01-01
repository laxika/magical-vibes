package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "KTK", collectorNumber = "111")
@CardRegistration(set = "A25", collectorNumber = "134")
@CardRegistration(set = "DDT", collectorNumber = "51")
@CardRegistration(set = "ONC", collectorNumber = "100")
public class HordelingOutburst extends Card {

    public HordelingOutburst() {
        addSpellEffect(CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN).withAmount(3));
    }
}
