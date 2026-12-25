package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.DiscoverEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "LCI", collectorNumber = "142")
public class DaringDiscovery extends Card {

    public DaringDiscovery() {
        target(TargetFilters.creature(), 0, 3)
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()))
                .addSpellEffect(new DiscoverEffect(4));
    }
}
