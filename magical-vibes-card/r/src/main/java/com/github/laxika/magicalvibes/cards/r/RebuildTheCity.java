package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;


@CardRegistration(set = "MAT", collectorNumber = "43")
@CardRegistration(set = "MAT", collectorNumber = "93")
@CardRegistration(set = "MAT", collectorNumber = "143")
@CardRegistration(set = "MAT", collectorNumber = "178")
@CardRegistration(set = "MAT", collectorNumber = "222")
public class RebuildTheCity extends Card {

    public RebuildTheCity() {
        target(TargetFilters.land()).addSpellEffect(CreateTokenCopyOfTargetPermanentEffect.ofTarget().withAmount(3)
                .except(CopyExceptions.stillA(CardType.CREATURE).alsoWithBasePowerToughness(3, 3)
                .alsoWithKeywords(Keyword.VIGILANCE, Keyword.MENACE)));
    }
}
