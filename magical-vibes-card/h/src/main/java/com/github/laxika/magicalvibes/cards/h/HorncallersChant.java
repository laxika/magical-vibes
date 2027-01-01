package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PopulateEffect;


@CardRegistration(set = "RTR", collectorNumber = "128")
@CardRegistration(set = "RVR", collectorNumber = "147")
public class HorncallersChant extends Card {

    public HorncallersChant() {
        // Create a 4/4 green Rhino creature token with trample, then populate.
        addSpellEffect(CreateTokenEffect.creature("Rhino", 4, 4, CardColor.GREEN, CardSubtype.RHINO)
                .withKeywords(Keyword.TRAMPLE));
        addSpellEffect(new PopulateEffect());
    }
}
