package com.github.laxika.magicalvibes.model.effect;

/**
 * Static effect that gives the creature spells its controller casts offspring with the supplied cost (CR 702.175a),
 * from whichever zone they are cast. {@code AdditionalSpellCostService.extractAndRemove} offers the cost as a
 * single-payment {@link RepeatableAdditionalManaCost}, so it is an instance of its own beside a printed or perpetually
 * granted offspring (CR 702.175b); as the spell becomes cast it gains the enters trigger that reads that payment, which
 * the permanent it becomes keeps (CR 400.7b).
 */
public record GrantOffspringToCreatureSpellsEffect(String offspringCost) implements CardEffect {
}
