package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PopulateEffect;


@CardRegistration(set = "RTR", collectorNumber = "154")
public class CoursersAccord extends Card {

    public CoursersAccord() {
        // Create a 3/3 green Centaur creature token, then populate.
        addSpellEffect(CreateTokenEffect.creature("Centaur", 3, 3, CardColor.GREEN, CardSubtype.CENTAUR));
        addSpellEffect(new PopulateEffect());
    }
}
