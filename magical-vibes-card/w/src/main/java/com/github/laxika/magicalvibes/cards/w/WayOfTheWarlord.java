package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "255")
public class WayOfTheWarlord extends Card {

    public WayOfTheWarlord() {
        // When Way of the Warlord enters, empower Jace 5.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(5));

        // Planeswalkers you control have "[−4]: This planeswalker deals 2 damage to up to one target creature or
        // planeswalker and 2 damage to target player."
        // Position 0 is the required player; position 1 the optional creature or planeswalker.
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        false, null,
                        List.of(SequenceEffect.simultaneous(
                                DealDamageEffect.toAnyTargetInGroup(2, 0),
                                DealDamageEffect.toTargetOfGroup(1, new Fixed(2)))),
                        "−4: This planeswalker deals 2 damage to up to one target creature or planeswalker "
                                + "and 2 damage to target player.",
                        null, -4, null, null,
                        List.<TargetFilter>of(
                                new PlayerPredicateTargetFilter(
                                        new PlayerRelationPredicate(PlayerRelation.ANY),
                                        "Target must be a player"),
                                new PermanentPredicateTargetFilter(
                                        new PermanentAnyOfPredicate(List.of(
                                                new PermanentIsCreaturePredicate(),
                                                new PermanentIsPlaneswalkerPredicate())),
                                        "Target must be a creature or planeswalker")),
                        1, 2),
                Subjects.permanentsYouControl(),
                new PermanentIsPlaneswalkerPredicate()));
    }
}
