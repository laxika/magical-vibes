package com.github.laxika.magicalvibes.model.filter;

/** Matches a creature that was declared as an attacker at some point this turn. */
public record PermanentAttackedThisTurnPredicate() implements PermanentHistoryPredicate {
}
