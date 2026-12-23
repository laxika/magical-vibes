package com.github.laxika.magicalvibes.model;

import java.util.Objects;
import java.util.UUID;

/**
 * An activation stopped to ask its player which objects pay one of its costs (CR 601.2h via 602.2b), or how many
 * Phyrexian mana symbols of its mana cost are paid with life (CR 107.4f, 601.2b): the request as made so far, which the
 * answer completes with {@code ActivationRequest.Builder#pay}/{@code payMore} under {@code costKey}, or with its
 * {@code phyrexianLifeCount}, before the activation is made again. Nothing has been paid yet.
 *
 * @param playerId the player activating the ability, who answers
 * @param request  the activation request, naming the objects chosen for its costs so far
 * @param costKey  the cost the open prompt asks about; {@code null} while it asks about the Phyrexian mana
 */
public record PendingActivation(UUID playerId, ActivationRequest request, CostKey costKey) {

    public PendingActivation {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(request, "request");
    }

    /** Whether the open prompt asks how many Phyrexian mana symbols are paid with life. */
    public boolean asksPhyrexianLife() {
        return costKey == null;
    }
}
