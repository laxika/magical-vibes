package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "OPC2", collectorNumber = "25")
@CardRegistration(set = "OPCA", collectorNumber = "52")
public class MountKeralia extends Card {

    public MountKeralia() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                PutCountersEffect.onSelf(CounterType.PRESSURE));
        addTrigger(Triggers.planeswalkAwayFromThis(),
                DealDamageEffect.toEachCreatureAndPlaneswalker(new CountersOnSource(CounterType.PRESSURE)));
        addTrigger(Triggers.chaosEnsues(),
                PreventDamageEffect.to(Subjects.permanentsYouControl())
                        .from(new PermanentNamedPredicate("Mount Keralia")).lasting(Duration.PERMANENT));
    }
}
