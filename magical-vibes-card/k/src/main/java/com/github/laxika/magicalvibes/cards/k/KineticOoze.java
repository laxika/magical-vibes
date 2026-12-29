package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DoublePlusOneCountersOnTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOC", collectorNumber = "39")
@CardRegistration(set = "SOC", collectorNumber = "87")
public class KineticOoze extends Card {

    public KineticOoze() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));

        PermanentPredicate artifactOrEnchantmentWithManaValueAtMostX = new PermanentAllOfPredicate(List.of(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsArtifactPredicate(),
                        new PermanentIsEnchantmentPredicate())),
                new PermanentManaValueAtMostXPredicate()));
        var destroyTargetPermanent = new DestroyTargetPermanentEffect();
        target(new PermanentPredicateTargetFilter(
                        artifactOrEnchantmentWithManaValueAtMostX,
                        "Target must be an artifact or enchantment with mana value X or less"), 0, 1)
                .bindEffect(destroyTargetPermanent);


        PermanentPredicate otherCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentNotPredicate(new PermanentIsSourceCardPredicate())));
        var conditional = new ConditionalEffect(Conditions.xAtLeast(10),
                                new DoublePlusOneCountersOnTargetCreatureEffect());
        targetUpTo(new FixedIfCondition(Conditions.xAtLeast(10), Integer.MAX_VALUE, 0),
                new PermanentPredicateTargetFilter(otherCreature, "Targets must be other creatures"), Integer.MAX_VALUE)
                .bindEffect(conditional);
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                destroyTargetPermanent,
                new ConditionalEffect(Conditions.xAtLeast(5), new DrawCardEffect()),
                conditional);
    }
}
