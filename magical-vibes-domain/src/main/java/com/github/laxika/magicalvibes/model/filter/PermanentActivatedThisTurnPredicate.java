package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches permanents an activated ability of which was activated this turn, a mana ability included, even when the
 * permanent has lost that ability or become a copy of something else since.
 */
public record PermanentActivatedThisTurnPredicate() implements PermanentHistoryPredicate {
}
