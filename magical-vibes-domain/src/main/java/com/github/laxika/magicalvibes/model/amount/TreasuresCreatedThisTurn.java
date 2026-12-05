package com.github.laxika.magicalvibes.model.amount;

/**
 * "The number of Treasure tokens you created this turn": "you" is the controller of the spell or ability (CR 109.5),
 * also when another player creates or is dealt the amount ("target opponent creates X Treasure tokens").
 */
public record TreasuresCreatedThisTurn() implements DynamicAmount {
}
