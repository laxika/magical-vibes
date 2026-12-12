package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "103")
public class Gardenize extends Card {

    public Gardenize() {
        // Whenever a creature you control dies, put a charge counter on this enchantment.
        addTrigger(Triggers.creatureDies(ObjectRelation.YOU_CONTROL),
                PutCountersEffect.onSelf(CounterType.CHARGE));

        // At the beginning of your first main phase, add {G} for each charge counter on this enchantment.
        addTrigger(Triggers.precombatMainPhase(ActivePlayer.YOU),
                new AwardManaEffect(ManaColor.GREEN, new CountersOnSource(CounterType.CHARGE)));
    }
}
