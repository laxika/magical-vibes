package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "C20", collectorNumber = "19")
public class YannikScavengingSentinel extends Card {

    private static final String PARTNER_NAME = "Nikara, Lair Scavenger";

    public YannikScavengingSentinel() {
        var partnerWith = new MayEffect(
                new SearchLibraryEffect(new CardNamedPredicate(PARTNER_NAME))
                        .searchedBy(Subjects.targetPlayer()),
                "Have target player put " + PARTNER_NAME + " into their hand from their library?",
                null,
                MayChoicePlayer.TARGET_PLAYER);
        var partnerTarget = target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player."));
        registerEffectTargetIndex(partnerWith, partnerTarget.getIndex());
        addTrigger(Triggers.enters(ObjectRelation.THIS), partnerWith);

        var anotherCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())));
        var distributeCounters =
                DistributeCountersAmongTargetsEffect.chosenAmongAnyNumberOfTargetCreatures(
                        CounterType.PLUS_ONE_PLUS_ONE, AmountThisWay.exiledPower(), null);
        var counterTargets = target(TargetFilters.creature(), 0, 99);
        registerEffectTargetIndex(distributeCounters, counterTargets.getIndex());
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), anotherCreature),
                        "another creature you control").toExileUntilThisLeaves(),
                ExileTargetPermanentUntilSourceLeavesEffect.chosen(),
                new ConditionalEffect(HappenedThisWay.exiled(),
                        new QueueReflexiveAbilityEffect(distributeCounters))));
    }
}
