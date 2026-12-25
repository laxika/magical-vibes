package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * The number of matching cards put into the graveyards of the players in scope from anywhere this turn, read from the
 * turn's history. Tokens aren't cards (CR 108.2b); a card put there twice counts twice (CR 400.7), and one that has left
 * since still counts. "Descended" is one or more permanent cards.
 */
public record CardsPutIntoGraveyardThisTurn(CardPredicate filter, CountScope scope) implements DynamicAmount {
}
