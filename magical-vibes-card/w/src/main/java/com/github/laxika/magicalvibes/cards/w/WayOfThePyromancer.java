package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "254")
public class WayOfThePyromancer extends Card {

    public WayOfThePyromancer() {
        // When Way of the Pyromancer enters, empower Jace 2.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(2));

        // Planeswalkers you control have "[+1]: Add {R}." (a loyalty ability, so it uses the stack)
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        +1,
                        List.of(new AwardManaEffect(ManaColor.RED, 1)),
                        "+1: Add {R}."),
                Subjects.permanentsYouControl(),
                new PermanentIsPlaneswalkerPredicate()));
    }
}
