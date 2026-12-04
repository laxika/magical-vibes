package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.ChooseOptionEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NCC", collectorNumber = "22")
@CardRegistration(set = "NCC", collectorNumber = "123")
public class AvenCourier extends Card {

    public AvenCourier() {
        target(TargetFilters.permanentYouControl()).addTrigger(Triggers.attacks(),
                ChooseOptionEffect.counterKindOn(Subjects.permanentsYouControl()),
                PutCountersEffect.withResolutionCondition(CounterType.CHOSEN, 1,
                        new PermanentNotPredicate(new PermanentHasCountersPredicate(CounterType.CHOSEN))));
    }
}
