package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.RevealUntilCardPredicateRestOnBottomRandomEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "87")
public class IdentityEcho extends Card {

    public IdentityEcho() {
        // {3}{R}: Exile target creature or planeswalker you control. Reveal until a creature or planeswalker card,
        // put it onto the battlefield and the rest on the bottom in a random order. Activate only as a sorcery.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{R}",
                List.of(
                        new ExileTargetPermanentEffect(),
                        new RevealUntilCardPredicateRestOnBottomRandomEffect(
                                new CardAnyOfPredicate(List.of(
                                        new CardTypePredicate(CardType.CREATURE),
                                        new CardTypePredicate(CardType.PLANESWALKER))),
                                LibrarySearchDestination.BATTLEFIELD)),
                "{3}{R}: Exile target creature or planeswalker you control. Reveal cards from the top of your library "
                        + "until you reveal a creature or planeswalker card. Put that card onto the battlefield and the "
                        + "rest on the bottom of your library in a random order. Activate only as a sorcery.",
                new ControlledPermanentPredicateTargetFilter(
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentIsPlaneswalkerPredicate())),
                        "Target must be a creature or planeswalker you control"),
                null,
                null,
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
