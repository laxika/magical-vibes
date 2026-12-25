package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.ManaColor;

import java.util.Set;

/**
 * The controller's devotion to {@code colors}: the mana symbols of any of those colors in the mana costs of the
 * permanents they control, a hybrid symbol of two of them once (CR 700.5), plus any devotion increases (Altar of the
 * Pantheon).
 */
public record Devotion(Set<ManaColor> colors) implements DynamicAmount {

    public Devotion {
        colors = Set.copyOf(colors);
    }

    public Devotion(ManaColor... colors) {
        this(Set.of(colors));
    }
}
