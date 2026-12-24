package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.PreventionRider;

import java.util.Objects;
import java.util.UUID;

/**
 * What a prevention effect still does for the damage it prevented in the damage event being dealt (CR 615.5). The
 * damage of one event is dealt at once, so what the effect prevented is added up here, and the rest of the effect
 * happens once, for the total, when the event has been dealt.
 *
 * @param effect                what identifies the prevention effect among those of the event
 * @param rider                 what it does; its {@code card} is the one that does it
 * @param prevented             the damage it prevented so far
 * @param controllerId          the prevention effect's controller
 * @param sourcePermanentId     the permanent the prevention effect came from, or {@code null}
 * @param triggeringPermanentId the permanent the rider's {@code triggering()} names, or {@code null}
 * @param triggeringPlayerId    the controller of the source of the damage or, for each recipient, the player
 *                              it would be dealt to or whose permanent it would be dealt to; or {@code null}
 */
public record PendingPreventionRider(
        @InCopies(value = InCopies.Treatment.SHARED, why = "Only compared.") Object effect,
        PreventionRider rider, int prevented, UUID controllerId, UUID sourcePermanentId, UUID triggeringPermanentId,
        UUID triggeringPlayerId) {

    public PendingPreventionRider withPrevented(int newPrevented) {
        return new PendingPreventionRider(effect, rider, newPrevented, controllerId, sourcePermanentId,
                triggeringPermanentId, triggeringPlayerId);
    }

    /** This still doing only {@code rest}. */
    public PendingPreventionRider withRider(PreventionRider rest) {
        return new PendingPreventionRider(effect, rest, prevented, controllerId, sourcePermanentId,
                triggeringPermanentId, triggeringPlayerId);
    }

    /** Whether {@code other} is the same rider of the same effect about the same objects, whatever each prevented. */
    public boolean isSameRider(PendingPreventionRider other) {
        return effect.equals(other.effect) && switch (rider.each()) {
            case EVENT -> true;
            case SOURCE, RECIPIENT -> Objects.equals(triggeringPermanentId, other.triggeringPermanentId)
                    && Objects.equals(triggeringPlayerId, other.triggeringPlayerId);
        };
    }
}
