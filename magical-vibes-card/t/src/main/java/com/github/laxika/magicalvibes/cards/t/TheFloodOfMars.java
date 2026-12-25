package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WHO", collectorNumber = "45")
@CardRegistration(set = "WHO", collectorNumber = "360")
@CardRegistration(set = "WHO", collectorNumber = "650")
@CardRegistration(set = "WHO", collectorNumber = "951")
public class TheFloodOfMars extends Card {

    public TheFloodOfMars() {
        PermanentPredicate anotherCreatureOrLand = new PermanentAllOfPredicate(List.of(
                new PermanentNotPredicate(new PermanentIsSourceCardPredicate()),
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsLandPredicate()))));

        target(new PermanentPredicateTargetFilter(
                anotherCreatureOrLand,
                "Target must be another creature or land"))
                .addTrigger(Triggers.attacks(), new PutCountersEffect(CounterType.FLOOD),
                        new ConditionalEffect(
                        new TargetPermanentMatches(new PermanentIsCreaturePredicate()),
                        BecomeCopyOfSubjectEffect.of(Subjects.source()).by(Subjects.target())),
                        new ConditionalEffect(
                        new TargetPermanentMatches(new PermanentIsLandPredicate()),
                        new GrantStaticEffectToPermanentsEffect(
                                GrantSubtypeEffect.adds(CardSubtype.ISLAND), Subjects.target())));
    }
}
