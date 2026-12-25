package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;

import java.util.List;

@CardRegistration(set = "GPT", collectorNumber = "73")
public class RabbleRouser extends Card {

    public RabbleRouser() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.wasDealtDamageThisTurn()),
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1))));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{R}",
                List.of(BoostEffect.allCreatures(
                        new SourcePower(), new Fixed(0), new PermanentIsAttackingPredicate())),
                "{R}, {T}: Attacking creatures get +X/+0 until end of turn, where X is this creature's power."
        ));
    }
}
