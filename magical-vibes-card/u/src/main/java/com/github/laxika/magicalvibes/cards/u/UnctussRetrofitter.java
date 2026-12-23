package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ToxicEffect;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "ONE", collectorNumber = "76")
public class UnctussRetrofitter extends Card {

    public UnctussRetrofitter() {
        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentIsArtifactPredicate(), "Target must be an artifact you control"), 0, 1)
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        new AnimatePermanentsEffect(
                                4, 4, List.of(), Set.of(), null, Set.of(),
                                Subjects.target(), Duration.WHILE_SOURCE_ON_BATTLEFIELD).asArtifactCreature());
        addStaticEffect(new ToxicEffect(1));
    }
}
