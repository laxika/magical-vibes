package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M10", collectorNumber = "200")
@CardRegistration(set = "M11", collectorNumber = "194")
public class ProteanHydra extends Card {

    public ProteanHydra() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));
        addStaticEffect(PreventDamageEffect.to(Subjects.source()).andThen(PreventionRider.of(
                RemoveCountersEffect.fromSelf(CounterType.PLUS_ONE_PLUS_ONE, new EventValue())).countingUnpreventable()));
        addTrigger(Triggers.plusOneCounterRemovedFromThis(), RegisterDelayedStepTriggerEffect.aboutSourceAtNext(
                Triggers.endStep(ActivePlayer.ANY), PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, 2)));
    }
}
