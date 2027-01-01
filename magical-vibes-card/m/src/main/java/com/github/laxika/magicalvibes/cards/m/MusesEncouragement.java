package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "61")
public class MusesEncouragement extends Card {

    public MusesEncouragement() {
        addSpellEffect(
                CreateTokenEffect.creature("Elemental", 3, 3, List.of(CardColor.BLUE, CardColor.RED),
                        CardSubtype.ELEMENTAL)
                        .withKeywords(Keyword.FLYING));
        addSpellEffect(new SurveilEffect(2));
    }
}
