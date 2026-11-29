package com.github.laxika.magicalvibes.model.amount;

/**
 * The number of distinct colors of mana spent to cast the spell that caused the current triggered ability
 * ("where X is the number of colors of mana spent to cast it"), as recorded when that spell was cast.
 */
public record TriggeringSpellColorsSpentToCast() implements DynamicAmount {
}
