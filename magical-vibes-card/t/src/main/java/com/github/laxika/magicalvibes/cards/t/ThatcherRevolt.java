package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;


@CardRegistration(set = "AVR", collectorNumber = "158")
public class ThatcherRevolt extends Card {

    public ThatcherRevolt() {
        // Create three 1/1 red Human creature tokens with haste.
        addSpellEffect(CreateTokenEffect.creature("Human", 1, 1, CardColor.RED, CardSubtype.HUMAN).withAmount(3)
                .withKeywords(Keyword.HASTE));

        // Sacrifice those tokens at the beginning of the next end step.
        addSpellEffect(new SacrificeCreatedPermanentsAtEndStepEffect());
    }
}
