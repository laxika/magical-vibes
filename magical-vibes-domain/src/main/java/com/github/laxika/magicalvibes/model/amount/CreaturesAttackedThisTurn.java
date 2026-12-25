package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * The number of creatures the players in scope attacked with this turn. A creature that attacked in two combats is still
 * one creature.
 *
 * @param filter what each creature was as it was declared as an attacker, or {@code null} for any creature
 */
public record CreaturesAttackedThisTurn(CardPredicate filter, CountScope scope) implements DynamicAmount {

    public CreaturesAttackedThisTurn(CountScope scope) {
        this(null, scope);
    }
}
