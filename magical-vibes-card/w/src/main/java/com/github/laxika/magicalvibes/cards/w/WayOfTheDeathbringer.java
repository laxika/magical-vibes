package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "238")
public class WayOfTheDeathbringer extends Card {

    public WayOfTheDeathbringer() {
        // When Way of the Deathbringer enters, empower Jace 5.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(5));

        // Planeswalkers you control have "[−2]: You may sacrifice a creature. If you do, create a 4/4 green
        // Beast creature token with trample."
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        -2,
                        List.of(new MayEffect(
                                SequenceEffect.of(
                                        new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(),
                                                Subjects.you()),
                                        new ConditionalEffect(HappenedThisWay.sacrificed(),
                                                new CreateTokenEffect("Beast", 4, 4, CardColor.GREEN,
                                                        List.of(CardSubtype.BEAST), Set.of(Keyword.TRAMPLE),
                                                        Set.of()))),
                                "Sacrifice a creature?")),
                        "−2: You may sacrifice a creature. If you do, create a 4/4 green Beast creature token "
                                + "with trample."),
                Subjects.permanentsYouControl(),
                new PermanentIsPlaneswalkerPredicate()));
    }
}
