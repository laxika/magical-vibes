package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.TimesSourceAttacked;
import com.github.laxika.magicalvibes.model.condition.ControllerMainPhase;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ZNR", collectorNumber = "150")
@CardRegistration(set = "EOC", collectorNumber = "89")
public class MoraugFuryOfAkoum extends Card {

    public MoraugFuryOfAkoum() {
        addStaticEffect(new DynamicStaticBoostEffect(TimesSourceAttacked.thisTurn(), new Fixed(0),
                Subjects.creaturesYouControl(), null, true));
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL),
                TriggerOptions.DEFAULT.withInterveningIf(new ControllerMainPhase()),
                new AdditionalCombatPhaseEffect(1,
                        new UntapPermanentsEffect(Subjects.controlledBy(Subjects.you(),
                                new PermanentIsCreaturePredicate()))));
    }
}
