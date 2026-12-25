package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * The number of creatures put into a graveyard from the battlefield this turn, summed over the players in scope, each
 * counting the creatures it controlled as they died (read from the turn's history).
 *
 * @param filter what each creature was as it last existed on the battlefield, or {@code null} for any creature
 */
public record CreatureDeathsThisTurn(CardPredicate filter, CountScope scope) implements DynamicAmount {

    public CreatureDeathsThisTurn(CountScope scope) {
        this(null, scope);
    }
}
