package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a card owned by the player the triggered ability's event was about: "target face-up card they own in exile"
 * of a "deals combat damage to a player" trigger, where that player is the player dealt damage (Time Reaper). The
 * target is chosen with the event's player as the ability goes on the stack (CR 603.3d) and checked against the stack
 * entry's triggering player as it resolves; both bind it with the card's owner
 * ({@code PredicateEvaluationService.bindTriggeringPlayerOwner}). Elsewhere, with no triggering player, it matches
 * nothing.
 */
public record CardOwnedByTriggeringPlayerPredicate() implements CardPredicate {
}
