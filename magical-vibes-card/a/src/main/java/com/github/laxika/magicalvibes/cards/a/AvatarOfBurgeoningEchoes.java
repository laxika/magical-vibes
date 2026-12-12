package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "122")
public class AvatarOfBurgeoningEchoes extends Card {

    public AvatarOfBurgeoningEchoes() {
        // Landfall — Whenever a land you control enters, empower Jace 2.
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL), new EmpowerJaceEffect(2));

        // Planeswalkers you control have "[−10]: Put a +1/+1 counter on target creature for each land you control."
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        -10,
                        List.of(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE,
                                new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER))),
                        "-10: Put a +1/+1 counter on target creature for each land you control.",
                        TargetFilters.creature()),
                Subjects.permanentsYouControl(),
                new PermanentIsPlaneswalkerPredicate()));
    }
}
