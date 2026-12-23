package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.amount.ColorsSpentToCast;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "5DN", collectorNumber = "121")
@CardRegistration(set = "HOP", collectorNumber = "113")
@CardRegistration(set = "MM2", collectorNumber = "211")
@CardRegistration(set = "MMA", collectorNumber = "206")
@CardRegistration(set = "EOC", collectorNumber = "136")
@CardRegistration(set = "C16", collectorNumber = "252")
public class EtchedOracle extends Card {

    public EtchedOracle() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new ColorsSpentToCast()));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(
                        new RemoveCounterFromSourceCost(4, CounterType.PLUS_ONE_PLUS_ONE),
                        new DrawCardEffect(3, Subjects.targetPlayer())
                ),
                "{1}, Remove four +1/+1 counters from Etched Oracle: Target player draws three cards.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.ANY),
                        "Target must be a player"
                )
        ));
    }
}
