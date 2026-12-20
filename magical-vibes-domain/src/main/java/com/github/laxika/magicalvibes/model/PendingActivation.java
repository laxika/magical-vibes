package com.github.laxika.magicalvibes.model;

import java.util.Objects;
import java.util.UUID;

/**
 * An activation stopped to ask its player which objects pay one of its costs (CR 601.2h via 602.2b): the request as
 * made so far, which the answer completes with {@code ActivationRequest.Builder#pay}/{@code payMore} under
 * {@code costKey} before the activation is made again. Nothing has been paid yet.
 *
 * @param playerId the player activating the ability, who answers
 * @param request  the activation request, naming the objects chosen for its costs so far
 * @param costKey  the cost the open prompt asks about
 */
public record PendingActivation(UUID playerId, ActivationRequest request, CostKey costKey) {

    public PendingActivation {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(costKey, "costKey");
    }
}
