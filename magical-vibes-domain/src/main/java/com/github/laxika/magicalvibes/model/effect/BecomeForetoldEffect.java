package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "It becomes foretold" after an exile step: each card {@code cards} names that is in exile becomes a foretold card
 * that its owner may cast for its foretell cost after the turn it became foretold (CR 702.143d), whoever controlled
 * the effect.
 *
 * @param cards     which cards
 * @param reducedBy "its foretell cost is its mana cost reduced by {N}": the foretell cost the effect gives it;
 *                  {@code null} when the effect gives none and the card keeps any foretell cost it has
 *                  ({@link #withItsOwnForetellCost})
 */
public record BecomeForetoldEffect(CardSubject cards, Integer reducedBy) implements CardEffect {

    public BecomeForetoldEffect {
        Objects.requireNonNull(cards, "cards");
        if (cards.declaresTarget() || reducedBy != null && reducedBy < 0) {
            throw new IllegalArgumentException("The step names the cards an earlier step moved: " + cards);
        }
    }

    /**
     * "It becomes foretold" with no foretell cost given: the card may be cast for the foretell cost it has, and for
     * none if it has none (The Foretold Soldier's copy ruling).
     */
    public static BecomeForetoldEffect withItsOwnForetellCost(CardSubject cards) {
        return new BecomeForetoldEffect(cards, null);
    }
}
