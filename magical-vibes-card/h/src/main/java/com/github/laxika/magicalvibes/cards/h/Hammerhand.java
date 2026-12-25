package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M15", collectorNumber = "147")
@CardRegistration(set = "IMA", collectorNumber = "132")
@CardRegistration(set = "DMU", collectorNumber = "129")
@CardRegistration(set = "E01", collectorNumber = "52")
public class Hammerhand extends Card {

    public Hammerhand() {
        // The enchant target and the ETB "can't block" target may be the same creature.
        setAllowSharedTargets(true);

        // Enchant creature — enchanted creature gets +1/+1 and has haste.
        target(TargetFilters.creature())
                .addStaticEffect(new StaticBoostEffect(1, 1, Subjects.attachedCreature()))
                .addStaticEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.attachedCreature()));

        // When this Aura enters, target creature can't block this turn.
        target(TargetFilters.creature())
                .addTrigger(Triggers.enters(ObjectRelation.THIS), ApplyRuleToPermanentEffect.untilEndOfTurn(
                        new CantBlockEffect(), Subjects.target()));
    }
}
