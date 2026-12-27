package com.github.laxika.magicalvibes.model.amount;

/**
 * The amount of mana spent from snow sources to cast the spell this amount belongs to.
 */
public record SnowManaSpentToCast() implements DynamicAmount {

    @Override
    public boolean isEntryFact() {
        return true;
    }
}
