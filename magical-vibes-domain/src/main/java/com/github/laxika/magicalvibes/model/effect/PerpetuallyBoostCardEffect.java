package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

/**
 * "[It] perpetually gets +P/+T" (digital only). With {@code cards}, the cards that subject names ("the duplicate", "that
 * card", "that creature": {@code Subjects.cardsOf(...)}); without, the ability's own card ("this
 * creature perpetually gets +1/+1", {@link #toThisCard}), while it is still the object the ability refers to: the source permanent,
 * the card in the graveyard or exile stay its ability works from, the card in the hand its ability was activated from,
 * or the permanent this resolution returned it as (CR 400.7, 400.7e, 400.7j). The change is made to the physical card,
 * so a copying permanent's own card is changed.
 */
public record PerpetuallyBoostCardEffect(DynamicAmount powerBoost, DynamicAmount toughnessBoost,
                                         CardSubject cards)
        implements CardEffect {

    /** "This creature perpetually gets +N/+M": the ability's own card. */
    public static PerpetuallyBoostCardEffect toThisCard(int powerBoost, int toughnessBoost) {
        return toThisCard(new Fixed(powerBoost), new Fixed(toughnessBoost));
    }

    /** "This creature perpetually gets +X/+Y": the ability's own card, the amounts read as the ability resolves. */
    public static PerpetuallyBoostCardEffect toThisCard(DynamicAmount powerBoost, DynamicAmount toughnessBoost) {
        return new PerpetuallyBoostCardEffect(powerBoost, toughnessBoost, null);
    }

    /** "It perpetually gets +N/+M" of the cards {@code cards} names. */
    public static PerpetuallyBoostCardEffect toCards(CardSubject cards, int powerBoost, int toughnessBoost) {
        return new PerpetuallyBoostCardEffect(new Fixed(powerBoost), new Fixed(toughnessBoost), cards);
    }

    /** "It perpetually gets +X/+Y" of the cards {@code cards} names, the amounts read as the ability resolves. */
    public static PerpetuallyBoostCardEffect toCards(CardSubject cards, DynamicAmount powerBoost,
                                                     DynamicAmount toughnessBoost) {
        return new PerpetuallyBoostCardEffect(powerBoost, toughnessBoost, cards);
    }
}
