package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

public class SqueakBy extends Card {

    public SqueakBy() {
        target(TargetFilters.creatureYouControl())
                .addSpellEffect(BoostEffect.target(1, 1))
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new CanBeBlockedOnlyByFilterEffect(
                        new PermanentPowerAtMostPredicate(2),
                        "creatures with power 2 or less"), Subjects.target()));
    }
}
