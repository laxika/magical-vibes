package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

/** Offers a selected card for the battlefield, holding a revealed card out until the decision. */
public record MayPutSelectedCardOntoBattlefieldEffect(
        int manaValueAtMost,
        CardPredicate predicate,
        boolean tapped,
        boolean grantHaste
) implements CardEffect {

    /** Offers a creature with the given mana value for the battlefield with haste. */
    public MayPutSelectedCardOntoBattlefieldEffect(int manaValueAtMost) {
        this(manaValueAtMost, new CardTypePredicate(CardType.CREATURE), false, true);
    }

}
