package com.github.laxika.magicalvibes.model.filter;

/** Matches creatures attacking the player remembered by the source permanent. */
public record PermanentIsAttackingRememberedPlayerPredicate() implements PermanentCombatPredicate {
}
