package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PlaneswalkersYouControlSurviveZeroLoyaltyEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "64")
public class SanctumLurker extends Card {

    public SanctumLurker() {
        // When this creature enters, empower Jace 1.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(1));

        // Planeswalkers you control aren't put into their owners' graveyards for having 0 loyalty.
        addStaticEffect(new PlaneswalkersYouControlSurviveZeroLoyaltyEffect());

        // Planeswalkers you control have "[+2]: This planeswalker deals 1 damage to each opponent and you gain 1 life."
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        +2,
                        List.of(DealDamageEffect.to(Subjects.eachOpponent(), 1), new GainLifeEffect(1)),
                        "+2: This planeswalker deals 1 damage to each opponent and you gain 1 life."),
                Subjects.permanentsYouControl(),
                new PermanentIsPlaneswalkerPredicate()));
    }
}
