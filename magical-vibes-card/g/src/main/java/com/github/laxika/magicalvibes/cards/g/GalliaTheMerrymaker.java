package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnteredBattlefieldThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "245")
public class GalliaTheMerrymaker extends Card {

    public GalliaTheMerrymaker() {
        // Each other creature you control with a +1/+1 counter on it has haste.
        addStaticEffect(new GrantKeywordEffect(
                Keyword.HASTE,
                Subjects.otherCreaturesYouControl(),
                new PermanentHasCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE)));

        // {1}{R}, {T}: Put a +1/+1 counter on target creature that entered this turn.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}{R}",
                List.of(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE)),
                "{1}{R}, {T}: Put a +1/+1 counter on target creature that entered this turn.",
                new PermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentEnteredBattlefieldThisTurnPredicate())),
                        "Target must be a creature that entered this turn")));
    }
}
