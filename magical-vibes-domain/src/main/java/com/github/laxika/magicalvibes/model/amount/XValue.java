package com.github.laxika.magicalvibes.model.amount;

/**
 * The snapshotted numeric context of the resolving stack entry ({@code StackEntry.xValue}) —
 * e.g. the mana spent to cast the triggering spell, or an X paid in a cost.
 */
public record XValue() implements DynamicAmount {

    /** The event already happened, so this is what it is however long the ability waits. */
    @Override
    public boolean isEventFact() {
        return true;
    }
}
