package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "FIN", collectorNumber = "44")
public class YoureNotAlone extends Card {

    public YoureNotAlone() {
        // Target creature gets +2/+2 until end of turn. If you control three or more creatures,
        // it gets an additional +2/+2 until end of turn instead.
        target(TargetFilters.creature())
                .addSpellEffect(BoostEffect.target(2, 2))
                .addSpellEffect(new ConditionalEffect(
                        Conditions.controlsAtLeast(3, new PermanentIsCreaturePredicate()),
                        BoostEffect.target(2, 2)));
    }
}
