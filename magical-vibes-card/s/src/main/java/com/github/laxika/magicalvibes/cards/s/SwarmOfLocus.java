package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "MB1", collectorNumber = "48")
public class SwarmOfLocus extends Card {

    public SwarmOfLocus() {
        // Whenever Swarm of Locus attacks, it gets +1/+0 until end of turn for each Locus you control.
        // Ruling: it counts both the creature type Locus and the land type Locus.
        addTrigger(Triggers.attacks(), BoostEffect.self(
                new PermanentCount(
                        new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.LOCUS, CardSubtype.LOCUS_CREATURE)),
                        CountScope.CONTROLLER),
                new Fixed(0)));
    }
}
