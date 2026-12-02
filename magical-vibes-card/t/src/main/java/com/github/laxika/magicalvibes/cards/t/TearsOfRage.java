package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DST", collectorNumber = "70")
public class TearsOfRage extends Card {

    public TearsOfRage() {
        // Cast this spell only during the declare attackers step.
        setSpellCastTimingRestriction(SpellCastTimingRestriction.DECLARE_ATTACKERS);

        // Attacking creatures you control get +X/+0 until end of turn, where X is the number of
        // attacking creatures.
        PermanentIsAttackingPredicate attacking = new PermanentIsAttackingPredicate();
        PermanentCount attackingCreatures = new PermanentCount(attacking, CountScope.ANY_PLAYER);
        addSpellEffect(BoostEffect.creaturesYouControl(attackingCreatures, new Fixed(0), attacking));

        // Sacrifice those creatures at the beginning of the next end step.
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutAtNext(Triggers.endStep(ActivePlayer.ANY),
                Subjects.controlledBy(Subjects.you(), attacking),
                new SacrificeSelfEffect(Subjects.triggeringAll())));
    }
}
