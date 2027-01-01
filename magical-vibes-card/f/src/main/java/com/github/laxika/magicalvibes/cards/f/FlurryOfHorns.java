package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "JOU", collectorNumber = "96")
public class FlurryOfHorns extends Card {

    public FlurryOfHorns() {
        addSpellEffect(CreateTokenEffect.creature("Minotaur", 2, 3, CardColor.RED, CardSubtype.MINOTAUR).withAmount(2)
                .withKeywords(Keyword.HASTE));
    }
}
