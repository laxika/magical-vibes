package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a card put into its owner's hand this turn that is still there, or a spell cast from there since ("a spell
 * from among cards put into your hand this turn"); a card that left the hand otherwise is a new object (CR 400.7).
 */
public record CardPutIntoHandThisTurnPredicate() implements CardPredicate {
}
