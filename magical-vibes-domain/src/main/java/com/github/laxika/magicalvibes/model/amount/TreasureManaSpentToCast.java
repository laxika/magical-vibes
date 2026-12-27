package com.github.laxika.magicalvibes.model.amount;

/**
 * The amount of mana produced by Treasures that was spent to cast the spell this amount belongs to.
 */
public record TreasureManaSpentToCast() implements DynamicAmount {

    @Override
    public boolean isEntryFact() {
        return true;
    }
}
