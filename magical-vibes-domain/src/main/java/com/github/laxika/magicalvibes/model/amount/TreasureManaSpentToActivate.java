package com.github.laxika.magicalvibes.model.amount;

/**
 * The amount of mana produced by Treasures that was spent to activate the resolving ability, or, for an ability that
 * triggers on an activation ("if mana from a Treasure was spent to activate it"), that activation.
 */
public record TreasureManaSpentToActivate() implements DynamicAmount {

    @Override
    public boolean isEventFact() {
        return true;
    }
}
