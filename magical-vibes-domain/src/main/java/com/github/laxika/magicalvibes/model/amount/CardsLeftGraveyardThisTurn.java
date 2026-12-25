package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/** The number of matching cards that left the graveyards of the players in scope this turn, for whatever zone. */
public record CardsLeftGraveyardThisTurn(CardPredicate filter, CountScope scope) implements DynamicAmount {
}
