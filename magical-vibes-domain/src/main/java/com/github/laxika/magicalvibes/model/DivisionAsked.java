package com.github.laxika.magicalvibes.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * A total a player divides among objects as an effect resolves ("distribute three +1/+1 counters among creatures you
 * control", "damage divided as its controller chooses among any number of [those]", CR 608.2d), asked about one of them
 * after another before anything happens. Kept by the entry as its progress and read by the place of the effect that
 * divides ({@link StackEntry#divisionAsked}); each answer resolves that effect again, which clears it as it begins.
 *
 * @param effectIndex the place of the dividing effect in the entry's effects to resolve
 * @param dividerId   the player who divides
 * @param recipientId the object whose share is being asked, or {@code null} once that was answered
 * @param shares      the shares answered so far, by recipient, in the order given
 */
public record DivisionAsked(int effectIndex, UUID dividerId, UUID recipientId, Map<UUID, Integer> shares)
        implements EntryProgress {

    public DivisionAsked {
        Objects.requireNonNull(dividerId, "dividerId");
        shares = Collections.unmodifiableMap(new LinkedHashMap<>(shares));
    }

    @Override
    public boolean goesOnWith(EntryProgress earlier) {
        return earlier instanceof DivisionAsked other && other.effectIndex == effectIndex;
    }

    /** The object being asked about gets {@code share}. */
    public DivisionAsked answered(int share) {
        if (recipientId == null) {
            throw new IllegalStateException("No share is being asked");
        }
        Map<UUID, Integer> given = new LinkedHashMap<>(shares);
        given.put(recipientId, share);
        return new DivisionAsked(effectIndex, dividerId, null, given);
    }
}
