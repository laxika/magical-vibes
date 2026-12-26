package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.ManaColor;

/**
 * How much mana of {@code color} was spent to cast the spell this amount belongs to, generic costs paid with that color
 * included. The spell keeps it from the moment it is cast and the permanent it becomes from there (CR 400.7d); 0 for
 * one that wasn't cast. "For each {G}{G} spent" is half of it, {@link Divided}.
 */
public record ManaOfColorSpentToCast(ManaColor color) implements DynamicAmount {

    @Override
    public boolean isEntryFact() {
        return true;
    }
}
