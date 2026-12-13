package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "207")
public class WayOfTheHealer extends Card {

    public WayOfTheHealer() {
        // When Way of the Healer enters, empower Jace 5.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(5));

        // Planeswalkers you control have "[−2]: Create a 2/2 colorless Wizard Soldier creature token
        // named Cadet. Surveil 1."
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        -2,
                        List.of(new CreateTokenEffect(1, "Cadet", 2, 2, null,
                                        List.of(CardSubtype.WIZARD, CardSubtype.SOLDIER), Set.of(), Set.of()),
                                new SurveilEffect(1)),
                        "-2: Create a 2/2 colorless Wizard Soldier creature token named Cadet. Surveil 1."),
                Subjects.permanentsYouControl(),
                new PermanentIsPlaneswalkerPredicate()));
    }
}
