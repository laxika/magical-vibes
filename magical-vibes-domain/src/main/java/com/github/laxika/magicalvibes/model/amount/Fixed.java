package com.github.laxika.magicalvibes.model.amount;

/** A constant amount. */
public record Fixed(int value) implements DynamicAmount {

    @Override
    public boolean isEventFact() {
        return true;
    }

    @Override
    public boolean isEntryFact() {
        return true;
    }
}
