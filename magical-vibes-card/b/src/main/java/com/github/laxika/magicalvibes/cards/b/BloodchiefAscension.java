package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.SourceCounterThreshold;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ZEN", collectorNumber = "82")
@CardRegistration(set = "TLE", collectorNumber = "23")
@CardRegistration(set = "CMM", collectorNumber = "139")
@CardRegistration(set = "CMM", collectorNumber = "504")
@CardRegistration(set = "CMM", collectorNumber = "636")
public class BloodchiefAscension extends Card {

    public BloodchiefAscension() {
        addTrigger(Triggers.endStep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.anOpponent(Conditions.lifeLostThisTurnAtLeast(2))),
                new MayEffect(PutCountersEffect.onSelf(CounterType.QUEST),
                        "Put a quest counter on Bloodchief Ascension?"));
        addTrigger(Triggers.putIntoGraveyardFromAnywhere(Triggers.NONTOKEN, ObjectRelation.OPPONENT_OWNS),
                TriggerOptions.DEFAULT.withInterveningIf(new SourceCounterThreshold(3, CounterType.QUEST)),
                new MayEffect(new LoseLifeEffect(2, Subjects.triggeringPlayer(), true),
                        "Have that player lose 2 life?"));
    }
}
