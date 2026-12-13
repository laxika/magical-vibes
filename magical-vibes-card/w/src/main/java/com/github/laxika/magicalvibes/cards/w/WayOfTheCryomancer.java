package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "223")
public class WayOfTheCryomancer extends Card {

    public WayOfTheCryomancer() {
        // When this enters, empower Jace 5.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(5));

        // Planeswalkers you control have "[−3]: When you next cast an instant or sorcery spell this turn,
        // copy that spell. You may choose new targets for the copy."
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        -3,
                        List.of(RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn(
                                CardPredicateUtils.instantOrSorcery(), List.of(new CopyTriggeringSpellEffect()))),
                        "−3: When you next cast an instant or sorcery spell this turn, copy that spell. "
                                + "You may choose new targets for the copy."),
                Subjects.permanentsYouControl(),
                new PermanentIsPlaneswalkerPredicate()));
    }
}
