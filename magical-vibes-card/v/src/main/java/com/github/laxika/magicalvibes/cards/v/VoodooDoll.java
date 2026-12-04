package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.condition.SourceUntapped;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "CHR", collectorNumber = "111")
@CardRegistration(set = "LEG", collectorNumber = "298")
@CardRegistration(set = "ME3", collectorNumber = "203")
public class VoodooDoll extends Card {

    public VoodooDoll() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), PutCountersEffect.onSelf(CounterType.PIN));
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new SourceUntapped()),
                new DestroyTargetPermanentEffect(Subjects.source()),
                DealDamageEffect.to(Subjects.you(), new CountersOnSource(CounterType.PIN)));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{X}{X}",
                List.of(DealDamageEffect.toAnyTarget(new CountersOnSource(CounterType.PIN))),
                "{X}{X}, {T}: This artifact deals damage equal to the number of pin counters on it to any target."
        ).withXEqualToSourceCounters(CounterType.PIN));
    }
}
