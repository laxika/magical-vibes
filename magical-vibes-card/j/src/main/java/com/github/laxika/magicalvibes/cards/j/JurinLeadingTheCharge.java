package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOpponentOfSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SLD", collectorNumber = "1240")
@CardRegistration(set = "SLX", collectorNumber = "27")
public class JurinLeadingTheCharge extends Card {

    public JurinLeadingTheCharge() {
        addStaticEffect(new MustBeBlockedIfAbleEffect());

        addTrigger(Triggers.attacks(), BoostEffect.perBoosted(
                Subjects.narrowed(Subjects.creaturesYouControl(),
                        new PermanentIsAttackingOpponentOfSourceControllerPredicate()),
                new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.DEFENDING_PLAYER),
                new Fixed(0)));
    }
}
