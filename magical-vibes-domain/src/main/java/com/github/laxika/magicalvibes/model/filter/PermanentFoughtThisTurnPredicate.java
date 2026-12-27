package com.github.laxika.magicalvibes.model.filter;

/** Matches creatures that have fought at least once during the current turn. */
public record PermanentFoughtThisTurnPredicate() implements PermanentHistoryPredicate {
}
