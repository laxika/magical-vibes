package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.CardSubtype;

/**
 * "Each Zubera that died this turn": the number of permanents with the creature type {@code subtype} that died this turn
 * in the requested scope, whether or not they were creatures.
 */
public record CreatureSubtypeDeathsThisTurn(CardSubtype subtype, CountScope scope)
        implements DynamicAmount {
}
