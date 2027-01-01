package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Retrace;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "EVE", collectorNumber = "98")
@CardRegistration(set = "EMA", collectorNumber = "214")
@CardRegistration(set = "CMD", collectorNumber = "188")
@CardRegistration(set = "C15", collectorNumber = "240")
@CardRegistration(set = "C21", collectorNumber = "211")
@CardRegistration(set = "NCC", collectorNumber = "333")
public class CallTheSkybreaker extends Card {

    public CallTheSkybreaker() {
        addSpellEffect(
                CreateTokenEffect.creature("Elemental", 5, 5, List.of(CardColor.BLUE, CardColor.RED),
                        CardSubtype.ELEMENTAL)
                        .withKeywords(Keyword.FLYING));
        addCastingOption(new Retrace());
    }
}
