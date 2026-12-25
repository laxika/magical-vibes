package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

@CardRegistration(set = "STX", collectorNumber = "60")
public class VortexRunner extends Card {

    public VortexRunner() {
        // As long as you control eight or more lands, this creature gets +1/+0 and can't be blocked.
        Condition eightLands = Conditions.controlsAtLeast(8, new PermanentIsLandPredicate());
        addStaticEffect(new ConditionalEffect(eightLands,
                new StaticBoostEffect(1, 0, Subjects.source())));
        addStaticEffect(new ConditionalEffect(eightLands,
                new GrantEffectEffect(new CantBeBlockedEffect(), Subjects.source())));
    }
}
