package com.github.laxika.magicalvibes.model.amount;

/**
 * The number of colors of mana spent to activate the resolving ability ("if exactly three colors of mana were spent
 * to activate this ability", Paragon of Modernity): colorless mana is no color. 0 for an entry no mana was spent on.
 * The spell's count is {@link ColorsSpentToCast}.
 */
public record ColorsSpentToActivate() implements DynamicAmount {
}
