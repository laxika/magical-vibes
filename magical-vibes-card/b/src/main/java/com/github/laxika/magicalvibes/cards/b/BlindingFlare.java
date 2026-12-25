package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "JOU", collectorNumber = "91")
public class BlindingFlare extends Card {

    public BlindingFlare() {
        // Strive — This spell costs {R} more to cast for each target beyond the first.
        setAdditionalManaCostPerExtraTarget("{R}");

        // Any number of target creatures can't block this turn.
        target(TargetFilters.creature(), 0, Integer.MAX_VALUE)
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()));
    }
}
