package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantBasicLandTypeToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "MOR", collectorNumber = "34")
public class Floodchaser extends Card {

    public Floodchaser() {
        // This creature enters with six +1/+1 counters on it.
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(6)));

        // This creature can't attack unless defending player controls an Island.
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                Conditions.defendingPlayer(new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.ISLAND))),
                "an Island"
        ));

        // {U}, Remove a +1/+1 counter from this creature: Target land becomes an Island until end of turn.
        // No "in addition to its other types" -> type-replacing (rule 305.7).
        addActivatedAbility(new ActivatedAbility(
                false,
                "{U}",
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.PLUS_ONE_PLUS_ONE),
                        new GrantBasicLandTypeToTargetEffect(Duration.UNTIL_END_OF_TURN, CardSubtype.ISLAND, true)
                ),
                "{U}, Remove a +1/+1 counter from Floodchaser: Target land becomes an Island until end of turn.",
                TargetFilters.land()
        ));
    }
}
