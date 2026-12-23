package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.SourceCounterThreshold;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DivisionMode;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;


@CardRegistration(set = "MSH", collectorNumber = "127")
public class DeathToOurEnemies extends Card {

    public DeathToOurEnemies() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                SequenceEffect.of(
                        CreateTokenEffect.ofTappedTreasureToken(1),
                        PutCountersEffect.onSelf(CounterType.PLAN)));

        PermanentPredicate anyTargetPermanent = TargetPredicates.anyTarget().permanentRestriction().orElseThrow();
        TargetFilter anyTarget = new AnyTargetPredicateTargetFilter(
                anyTargetPermanent,
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be any target");
        DealDividedDamageEffect damage = new DealDividedDamageEffect(
                new Fixed(7), null, DivisionMode.CHOSEN, anyTargetPermanent,
                2, true, false, true);

        target(anyTarget, 1, 2).addTrigger(Triggers.countersPutOnThis(),
                TriggerOptions.DEFAULT.withEventCondition(
                        new SourceCounterThreshold(4, CounterType.PLAN)),
                        SequenceEffect.of(new SacrificeSelfEffect(),
                                new ConditionalEffect(HappenedThisWay.sacrificed(), new QueueReflexiveAbilityEffect(damage))));
    }
}
