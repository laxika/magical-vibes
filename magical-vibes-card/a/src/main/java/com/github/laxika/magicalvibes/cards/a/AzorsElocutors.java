package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.WinGameEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "RTR", collectorNumber = "210")
public class AzorsElocutors extends Card {

    public AzorsElocutors() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                PutCountersEffect.onSelf(CounterType.FILIBUSTER),
                new ConditionalEffect(Conditions.countersOnSourceAtLeast(5, CounterType.FILIBUSTER),
                        new WinGameEffect())));

        addTrigger(Triggers.sourceDealsDamage(ObjectRelation.ANY).to(Recipient.player(DamagedPlayer.YOU)),
                RemoveCountersEffect.fromSelf(CounterType.FILIBUSTER, 1));
    }
}
