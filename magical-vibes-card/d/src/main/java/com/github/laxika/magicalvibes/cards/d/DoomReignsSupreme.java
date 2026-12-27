package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MSH", collectorNumber = "96")
public class DoomReignsSupreme extends Card {

    public DoomReignsSupreme() {
        addTrigger(Triggers.enters(
                        new PermanentHasSubtypePredicate(CardSubtype.VILLAIN),
                        ObjectRelation.YOU_CONTROL),
                SequenceEffect.of(
                        new LoseLifeEffect(1, Subjects.eachOpponent()),
                        new GainLifeEffect(1),
                        PutCountersEffect.onSelf(CounterType.PLAN)));

        addTrigger(Triggers.countersPutOnThis(), TriggerOptions.DEFAULT.withEventCondition(
                Conditions.countersOnSourceAtLeast(5, CounterType.PLAN)),
                SequenceEffect.of(new SacrificeSelfEffect(),
                        new ConditionalEffect(HappenedThisWay.sacrificed(), new QueueReflexiveAbilityEffect(
                                SequenceEffect.of(
                                        new DeclareTargetEffect(TargetSpec.harmful(TargetPredicates.players(
                                                new PlayerRelationPredicate(PlayerRelation.OPPONENT)))),
                                        ExileTopCardOfOwnLibraryEffect.of(
                                                Subjects.targetPlayerDeclaredElsewhere(), 5),
                                        CastCardsWithoutPayingManaCostEffect.upTo(2,
                                                Subjects.cardsThisWay(StepKind.EXILE)))))));
    }
}
