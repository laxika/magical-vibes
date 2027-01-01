package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "GPT", collectorNumber = "19")
@CardRegistration(set = "CMD", collectorNumber = "34")
@CardRegistration(set = "C19", collectorNumber = "75")
@CardRegistration(set = "KHC", collectorNumber = "33")
@CardRegistration(set = "SCD", collectorNumber = "36")
public class StormHerd extends Card {

    public StormHerd() {
        addSpellEffect(CreateTokenEffect.creature("Pegasus", 1, 1, CardColor.WHITE, CardSubtype.PEGASUS)
                .withAmount(new ControllerLifeTotal()).withKeywords(Keyword.FLYING));
    }
}
