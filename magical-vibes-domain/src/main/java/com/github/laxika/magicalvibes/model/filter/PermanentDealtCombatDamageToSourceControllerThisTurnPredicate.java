package com.github.laxika.magicalvibes.model.filter;

/** Matches a permanent that dealt combat damage to the source's controller this turn. */
public record PermanentDealtCombatDamageToSourceControllerThisTurnPredicate()
        implements PermanentHistoryPredicate {
}
