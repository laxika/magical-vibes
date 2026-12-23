package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.Set;

/** Lets the controller choose a card in hand that matches the filter, by default a creature card, and perpetually modifies it. */
public record PerpetuallyBoostCreatureCardInHandEffect(int powerBoost, int toughnessBoost, Set<Keyword> keywords,
                                                       CardPredicate cardFilter)
        implements CardEffect {

    public PerpetuallyBoostCreatureCardInHandEffect(int powerBoost, Set<Keyword> keywords) {
        this(powerBoost, 0, keywords, new CardTypePredicate(CardType.CREATURE));
    }

    public PerpetuallyBoostCreatureCardInHandEffect(int powerBoost, Set<Keyword> keywords, CardPredicate cardFilter) {
        this(powerBoost, 0, keywords, cardFilter);
    }

    public PerpetuallyBoostCreatureCardInHandEffect {
        keywords = Set.copyOf(keywords);
        if (cardFilter == null) {
            throw new IllegalArgumentException("A card filter is required");
        }
    }
}
