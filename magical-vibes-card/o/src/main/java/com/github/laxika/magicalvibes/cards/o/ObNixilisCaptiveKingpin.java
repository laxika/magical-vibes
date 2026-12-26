package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MAT", collectorNumber = "41")
@CardRegistration(set = "MAT", collectorNumber = "91")
@CardRegistration(set = "MAT", collectorNumber = "141")
@CardRegistration(set = "MAT", collectorNumber = "176")
@CardRegistration(set = "MAT", collectorNumber = "220")
public class ObNixilisCaptiveKingpin extends Card {

    public ObNixilisCaptiveKingpin() {
        // "Whenever one or more opponents each lose exactly 1 life": the life lost is the event's value.
        addTrigger(Triggers.opponentLosesLife(),
                TriggerOptions.DEFAULT.withEventCondition(AmountComparison.exactly(new EventValue(), 1)),
                SequenceEffect.of(
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                        new ExileTopCardMayPlayThisTurnEffect(1, false)
                                .until(Duration.UNTIL_YOUR_NEXT_END_STEP)));
    }
}
