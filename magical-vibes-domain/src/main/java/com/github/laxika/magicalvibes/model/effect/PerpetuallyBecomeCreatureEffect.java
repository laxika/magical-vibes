package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;

import java.util.Objects;

/**
 * "It perpetually becomes a 2/1 Rat creature in addition to its other types": a card perpetually becomes a
 * {@code power}/{@code toughness} {@code subtype} creature, keeping its other card types (digital only). Without
 * {@code cards} it is the source permanent's own card; "Forest cards in your hand and library perpetually become 3/4
 * Treefolk creatures in addition to their other types" is {@link #to} over each of the two zone sets (Wildgrove
 * Summoner).
 *
 * @param power     the new base power
 * @param toughness the new base toughness
 * @param subtype   the creature type it gains
 * @param cards     the cards that become creatures; {@code null} for the source permanent's card. Never a target
 */
public record PerpetuallyBecomeCreatureEffect(int power, int toughness, CardSubtype subtype, CardSubject cards)
        implements CardEffect {

    public PerpetuallyBecomeCreatureEffect {
        Objects.requireNonNull(subtype, "subtype");
        if (cards != null && cards.declaresTarget()) {
            throw new IllegalArgumentException("The cards are named, not targeted: " + cards);
        }
    }

    /** The source permanent's own card becomes the creature. */
    public PerpetuallyBecomeCreatureEffect(int power, int toughness, CardSubtype subtype) {
        this(power, toughness, subtype, null);
    }

    /** The cards {@code cards} names become the creature in place of the source's. */
    public PerpetuallyBecomeCreatureEffect to(CardSubject cards) {
        return new PerpetuallyBecomeCreatureEffect(power, toughness, subtype, Objects.requireNonNull(cards, "cards"));
    }
}
