package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches permanents that dealt damage — combat or noncombat, to any player or creature — this turn
 * ("target creature that dealt damage this turn", Avenging Arrow).
 *
 * <p>Evaluated against the turn's damage history ({@code DamageHistory}): the damage the candidate permanent dealt.
 *
 * <p>Not to be confused with {@link PermanentDealtDamageThisTurnPredicate}, which matches permanents
 * that <em>were</em> dealt damage, or {@link PermanentDealtDamageToSourceControllerThisTurnPredicate},
 * which narrows the victim to the source's controller.
 */
public record PermanentDealtDamageToAnythingThisTurnPredicate() implements PermanentHistoryPredicate {
}
