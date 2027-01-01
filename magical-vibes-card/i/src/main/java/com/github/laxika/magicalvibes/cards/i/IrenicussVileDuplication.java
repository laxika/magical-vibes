package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;


@CardRegistration(set = "HBG", collectorNumber = "123")
public class IrenicussVileDuplication extends Card {

    public IrenicussVileDuplication() {
        target(TargetFilters.creatureYouControl()).addSpellEffect(CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                .except(CopyExceptions.notLegendary().alsoWithKeywords(Keyword.FLYING)));
    }
}
