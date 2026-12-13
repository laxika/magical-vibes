package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.ControllerCastSpellThisTurn;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "257")
public class EdgarMoonlitSovereign extends Card {

    public EdgarMoonlitSovereign() {
        // "At the beginning of your end step, if you didn't cast a spell this turn, put two +1/+1 counters on Edgar."
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new NotCondition(new ControllerCastSpellThisTurn(null))),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, 2));

        // "{4}{G}: Put a +1/+1 counter on each creature you control with a +1/+1 counter on it."
        addActivatedAbility(new ActivatedAbility(false, "{4}{G}",
                List.of(PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE, 1,
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentHasCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE))))),
                "{4}{G}: Put a +1/+1 counter on each creature you control with a +1/+1 counter on it."));
    }
}
