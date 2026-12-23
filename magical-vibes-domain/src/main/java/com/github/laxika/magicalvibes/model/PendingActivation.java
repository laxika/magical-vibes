package com.github.laxika.magicalvibes.model;

import java.util.Objects;
import java.util.UUID;

/**
 * An activation stopped to ask its player which objects pay one of its costs (CR 601.2h via 602.2b), how many
 * Phyrexian mana symbols of its mana cost are paid with life (CR 107.4f, 601.2b), or how its targets divide an amount
 * (CR 601.2d): the request as made so far, which the answer completes with {@code ActivationRequest.Builder#pay}/{@code
 * payMore} under {@code costKey}, with its {@code phyrexianLifeCount} or with its {@code damageAssignments}, before the
 * activation is made again. Nothing has been paid yet.
 *
 * @param playerId     the player activating the ability, who answers
 * @param request      the activation request, naming the objects chosen for its costs so far
 * @param costKey      the cost the open prompt asks about; {@code null} while it asks about the Phyrexian mana or the
 *                     division
 * @param asksDivision whether the open prompt asks for the division
 */
public record PendingActivation(UUID playerId, ActivationRequest request, CostKey costKey, boolean asksDivision) {

    public PendingActivation {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(request, "request");
        if (asksDivision && costKey != null) {
            throw new IllegalArgumentException("A division is no cost");
        }
    }

    /** Waiting on the cost {@code costKey}, or on the Phyrexian mana when that is {@code null}. */
    public PendingActivation(UUID playerId, ActivationRequest request, CostKey costKey) {
        this(playerId, request, costKey, false);
    }

    /** Waiting on how the targets of {@code request} divide an amount. */
    public static PendingActivation forDivision(UUID playerId, ActivationRequest request) {
        return new PendingActivation(playerId, request, null, true);
    }

    /** Whether the open prompt asks how many Phyrexian mana symbols are paid with life. */
    public boolean asksPhyrexianLife() {
        return costKey == null && !asksDivision;
    }
}
