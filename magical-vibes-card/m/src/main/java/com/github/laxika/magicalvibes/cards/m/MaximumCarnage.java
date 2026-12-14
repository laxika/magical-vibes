package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SPM", collectorNumber = "83")
@CardRegistration(set = "SPM", collectorNumber = "225")
@CardRegistration(set = "OM1", collectorNumber = "87")
public class MaximumCarnage extends Card {

    public MaximumCarnage() {
        addTrigger(Triggers.chapter(1),
                GrantStaticEffectToPlayerEffect.untilYourNextTurn(
                        new MustAttackEffect(Subjects.allCreatures()).attackingAPlayerOtherThanYouIfAble()));
        addTrigger(Triggers.chapter(2), new AwardManaEffect(ManaColor.RED, 3));
        addTrigger(Triggers.chapter(3),
                DealDamageEffect.to(Subjects.eachOpponent(), 5));
    }
}
