package com.github.laxika.magicalvibes.model.amount;

/**
 * The number of creatures put into a graveyard from the battlefield this turn, summed over
 * the players in scope, each counting the creatures it controlled as they died (read from the turn's history).
 */
public record CreatureDeathsThisTurn(CountScope scope) implements DynamicAmount {
}
