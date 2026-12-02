package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YDFT", collectorNumber = "13")
public class GoblinCrashPilot extends Card {

    public GoblinCrashPilot() {
        addTrigger(Triggers.crewsVehicle(), SequenceEffect.of(
                new GrantKeywordEffect(Keyword.HASTE, Subjects.triggering()),
                RegisterDelayedStepTriggerEffect.aboutAtNext(Triggers.endStep(ActivePlayer.ANY), Subjects.triggering(),
                        SacrificeSelfEffect.ofTriggeringPermanent(),
                        new ConditionalEffect(
                                HappenedThisWay.toA(StepKind.SACRIFICE, new PermanentIsCreaturePredicate()),
                                new QueueReflexiveAbilityEffect(
                                        DealDamageEffect.toAnyTarget(AmountThisWay.sacrificedPower())
                                                .dealtBy(Subjects.departedThisWay(StepKind.SACRIFICE)))))));
    }
}
