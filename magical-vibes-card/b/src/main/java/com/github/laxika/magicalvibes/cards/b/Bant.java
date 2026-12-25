package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "OHOP", collectorNumber = "4")
@CardRegistration(set = "OPCA", collectorNumber = "15")
public class Bant extends Card {

    public Bant() {
        addStaticEffect(new GrantKeywordEffect(
                Keyword.EXALTED, Subjects.allCreatures()));

        PermanentAllOfPredicate eligibleCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentColorInPredicate(Set.of(CardColor.GREEN, CardColor.WHITE, CardColor.BLUE))));
        target(new PermanentPredicateTargetFilter(
                eligibleCreature,
                "Target must be a green, white, or blue creature"));
        addTrigger(Triggers.chaosEnsues(), SequenceEffect.of(
                new PutCountersEffect(CounterType.DIVINITY),
                GrantStaticEffectToPermanentsEffect.whileCounterRemains(new GrantKeywordEffect(
                        Keyword.INDESTRUCTIBLE,
                        Subjects.source(),
                        new PermanentHasCountersPredicate(CounterType.DIVINITY)),
                                Subjects.target(), CounterType.DIVINITY)));
    }
}
