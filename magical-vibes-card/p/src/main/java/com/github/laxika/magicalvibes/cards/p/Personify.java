package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.FlickerEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;


@CardRegistration(set = "ECL", collectorNumber = "28")
@CardRegistration(set = "ECL", collectorNumber = "402")
public class Personify extends Card {

    public Personify() {
        target(TargetFilters.creatureYouControl())
                .addSpellEffect(FlickerEffect.flickerTarget())
                .addSpellEffect(CreateTokenEffect.colorlessCreature("Shapeshifter", 1, 1, CardSubtype.SHAPESHIFTER)
                        .withKeywords(Keyword.CHANGELING));
    }
}
