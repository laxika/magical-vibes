package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "RTR", collectorNumber = "146")
@CardRegistration(set = "MM3", collectorNumber = "154")
@CardRegistration(set = "GK1", collectorNumber = "109")
@CardRegistration(set = "RVR", collectorNumber = "169")
public class CallOfTheConclave extends Card {

    public CallOfTheConclave() {
        // Create a 3/3 green Centaur creature token.
        addSpellEffect(CreateTokenEffect.creature("Centaur", 3, 3, CardColor.GREEN, CardSubtype.CENTAUR));
    }
}
