package com.github.laxika.magicalvibes.model.filter;

/** Matches permanents that were tapped to pay the source Vehicle's crew cost this turn. */
public record PermanentCrewedBySourceThisTurnPredicate() implements PermanentHistoryPredicate {
}
