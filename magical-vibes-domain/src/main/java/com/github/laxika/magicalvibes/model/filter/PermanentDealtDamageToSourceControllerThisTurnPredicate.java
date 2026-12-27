package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches permanents that dealt damage — combat or noncombat — to the source's controller this turn
 * ("target creature that dealt damage to you this turn", Giltspire Avenger).
 *
 * <p>Evaluated against the turn's damage history ({@code DamageHistory}): whether the candidate permanent dealt
 * damage to the source controller.
 */
public record PermanentDealtDamageToSourceControllerThisTurnPredicate() implements PermanentHistoryPredicate {
}
