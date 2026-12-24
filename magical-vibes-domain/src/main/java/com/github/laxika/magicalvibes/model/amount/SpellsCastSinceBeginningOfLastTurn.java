package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * The number of matching spells cast since the beginning of the controller's last turn: in that turn, the turns after it
 * and this one.
 */
public record SpellsCastSinceBeginningOfLastTurn(CardPredicate filter, CountScope scope)
        implements DynamicAmount {
}
