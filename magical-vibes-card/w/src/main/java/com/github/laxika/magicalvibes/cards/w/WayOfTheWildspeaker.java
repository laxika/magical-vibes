package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "268")
public class WayOfTheWildspeaker extends Card {

    public WayOfTheWildspeaker() {
        // When Way of the Wildspeaker enters, empower Jace 7.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(7));

        // Planeswalkers you control have "[−4]: Create a 4/4 green Beast creature token with trample."
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        -4,
                        List.of(new CreateTokenEffect("Beast", 4, 4, CardColor.GREEN,
                                List.of(CardSubtype.BEAST), Set.of(Keyword.TRAMPLE), Set.of())),
                        "-4: Create a 4/4 green Beast creature token with trample."),
                Subjects.permanentsYouControl(),
                new PermanentIsPlaneswalkerPredicate()));
    }
}
