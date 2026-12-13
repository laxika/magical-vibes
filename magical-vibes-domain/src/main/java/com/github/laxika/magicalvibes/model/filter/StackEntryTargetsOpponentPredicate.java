package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches spells or abilities that target at least one opponent of the evaluating source's
 * controller (the player, not their permanents). "Whenever you cast a spell that targets an
 * opponent or a creature an opponent controls" — Danitha, Spear of Agony, combined with
 * {@link StackEntryTargetsPermanentPredicate} in a {@link StackEntryAnyOfPredicate}.
 */
public record StackEntryTargetsOpponentPredicate() implements StackEntryPredicate {
}
