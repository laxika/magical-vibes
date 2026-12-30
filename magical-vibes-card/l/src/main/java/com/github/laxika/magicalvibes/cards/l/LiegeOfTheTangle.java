package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectsToCounterBearersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOM", collectorNumber = "123")
@CardRegistration(set = "2XM", collectorNumber = "174")
public class LiegeOfTheTangle extends Card {

    public LiegeOfTheTangle() {
        target(TargetFilters.landYouControl(), 0, 99)
                .addTrigger(Triggers.dealsCombatDamageToPlayer(),
                        new PutCountersEffect(CounterType.AWAKENING),
                        new GrantEffectsToCounterBearersEffect(CounterType.AWAKENING, List.of(
                                new GrantCardTypeEffect(CardType.CREATURE, Subjects.target()),
                                new GrantSubtypeEffect(CardSubtype.ELEMENTAL, Subjects.target(), true),
                                new GrantColorEffect(CardColor.GREEN, Subjects.target(), true),
                                new SetBasePowerToughnessEffect(8, 8, Subjects.target())), true));
    }
}
