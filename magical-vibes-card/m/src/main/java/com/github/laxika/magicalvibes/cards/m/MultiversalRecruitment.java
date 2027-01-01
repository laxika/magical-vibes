package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;


@CardRegistration(set = "MSC", collectorNumber = "629")
public class MultiversalRecruitment extends Card {

    public MultiversalRecruitment() {
        target(TargetFilters.creatureYouControl())
                .addSpellEffect(CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                        .except(CopyExceptions.notLegendary()));
        addCastingOption(new FlashbackCast("{5}{U}{U}"));
    }
}
