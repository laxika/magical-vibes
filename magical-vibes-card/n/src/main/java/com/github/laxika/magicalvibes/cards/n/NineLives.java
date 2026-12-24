package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M21", collectorNumber = "28")
@CardRegistration(set = "M21", collectorNumber = "344")
@CardRegistration(set = "SLD", collectorNumber = "793")
@CardRegistration(set = "MAR", collectorNumber = "3")
@CardRegistration(set = "OMB", collectorNumber = "3")
public class NineLives extends Card {

    public NineLives() {
        addStaticEffect(PreventDamageEffect.toYou().andThen(PreventionRider.forEachSource(
                PutCountersEffect.onSelf(CounterType.INCARNATION)).countingUnpreventable()));
        addTrigger(Triggers.state((gameData, sourcePermanent, controllerId) ->
                        sourcePermanent.getCounterCount(CounterType.INCARNATION) >= 9),
                new ExileTargetPermanentEffect(Subjects.source()));
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), new ControllerLosesGameEffect());
    }
}
