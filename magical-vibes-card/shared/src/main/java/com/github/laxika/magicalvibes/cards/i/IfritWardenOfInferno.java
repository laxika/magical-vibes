package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.SagaChapterTargetGroup;
import com.github.laxika.magicalvibes.model.condition.SourceCounterThreshold;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnTransformedEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

public class IfritWardenOfInferno extends Card {

    public IfritWardenOfInferno() {
        addTrigger(Triggers.chapter(1), FightEffect.fightsTarget(Subjects.source()));
        setSagaChapterTargetGroups(1, List.of(
                new SagaChapterTargetGroup(new PermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())
                        )),
                        "Target must be another creature"), 0, 1)));

        addBrimstoneEffects(2);
        addBrimstoneEffects(3);
    }

    private void addBrimstoneEffects(int chapter) {
        addTrigger(Triggers.chapter(chapter),
                new AwardManaEffect(ManaColor.RED, 4),
                new ConditionalEffect(
                        new SourceCounterThreshold(3, CounterType.LORE),
                        new ExileSelfAndReturnTransformedEffect()));
    }
}
