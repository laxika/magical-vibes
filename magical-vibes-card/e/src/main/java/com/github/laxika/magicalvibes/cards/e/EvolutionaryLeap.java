package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.RevealUntilCardPredicateRestOnBottomRandomEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "ORI", collectorNumber = "176")
@CardRegistration(set = "TSR", collectorNumber = "362")
@CardRegistration(set = "NCC", collectorNumber = "288")
public class EvolutionaryLeap extends Card {

    public EvolutionaryLeap() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{G}",
                List.of(
                        SacrificePermanentCost.creature(),
                        new RevealUntilCardPredicateRestOnBottomRandomEffect(
                                new CardTypePredicate(CardType.CREATURE),
                                LibrarySearchDestination.HAND)
                ),
                "{G}, Sacrifice a creature: Reveal cards from the top of your library until you reveal a creature card. Put that card into your hand and the rest on the bottom of your library in a random order."
        ));
    }
}
