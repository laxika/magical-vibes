package com.github.laxika.magicalvibes.model.action;

import java.util.UUID;

/**
 * One zone-change operation on one permanent an engine-built delayed triggered ability performs when its step begins
 * (see {@link DelayedPermanentActionKind}): what an engine mechanic (warp, blitz, unearth, a token "exiled at the
 * beginning of the next end step") asks to schedule. The ability it becomes is an ordinary delayed triggered ability
 * about the permanent, whose effect is the verb of its operation; it does nothing to a permanent that left the
 * battlefield by then (CR 603.7c). {@code cannotBeRegenerated} is honoured by the DESTROY kinds only (e.g. "destroy it
 * at end of combat, it can't be regenerated"). {@code returnsSourceIfSacrificed}: "sacrifice that creature. If you do,
 * return this card to the battlefield", the ability's source card (Shifty Doppelganger). A sacrifice is made by the
 * ability's controller, so it does nothing to a permanent that player no longer controls, unless
 * {@code currentControllerSacrifices}: then the permanent's controller sacrifices it, whoever that is.
 */
public record DelayedPermanentAction(UUID permanentId, DelayedPermanentActionKind kind, boolean cannotBeRegenerated,
                                     boolean returnsSourceIfSacrificed, boolean currentControllerSacrifices) {

    public DelayedPermanentAction(UUID permanentId, DelayedPermanentActionKind kind, boolean cannotBeRegenerated) {
        this(permanentId, kind, cannotBeRegenerated, false, false);
    }

    public DelayedPermanentAction(UUID permanentId, DelayedPermanentActionKind kind) {
        this(permanentId, kind, false);
    }
}
