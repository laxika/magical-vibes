package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PendingInteraction;

import java.util.Objects;

/**
 * The choice to cast a card from the bottom of a library for its reverse-miracle cost before {@code search}, which is
 * made once the choice is answered.
 */
public record MayCastForReverseMiracleCostEffect(PendingInteraction.LibrarySearch search) implements CardEffect {

    public MayCastForReverseMiracleCostEffect {
        Objects.requireNonNull(search, "search");
    }
}
