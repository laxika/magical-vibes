package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;

import java.util.Set;

/**
 * Internal marker for a free-cast offer whose card goes to its owner's hand if not cast: only a face with mana value
 * at most {@code maxManaValue} (any when null) and one of {@code castableTypes} (any when null or empty) may be cast.
 */
public record MayCastExiledCardWithoutPayingManaCostOrPutIntoHandEffect(Integer maxManaValue,
                                                                        Set<CardType> castableTypes)
        implements CardEffect {

    public MayCastExiledCardWithoutPayingManaCostOrPutIntoHandEffect() {
        this(null, null);
    }
}
