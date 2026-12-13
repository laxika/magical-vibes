package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CombatAttackTargetScope;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MaximumCombatCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "206")
public class TomikOrzhovLawmage extends Card {

    public TomikOrzhovLawmage() {
        // Planeswalkers you control have "No more than one creature can attack this planeswalker each combat."
        addStaticEffect(new GrantEffectEffect(
                new MaximumCombatCreaturesEffect(1, Integer.MAX_VALUE, CombatAttackTargetScope.SOURCE_PERMANENT),
                Subjects.permanentsYouControl(),
                new PermanentIsPlaneswalkerPredicate()));

        // {T}: Target creature with a +1/+1 counter on it gains flying until end of turn.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new GrantKeywordEffect(Keyword.FLYING, Subjects.target())),
                "{T}: Target creature with a +1/+1 counter on it gains flying until end of turn.",
                new PermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentHasCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE))),
                        "Target must be a creature with a +1/+1 counter on it")));
    }
}
