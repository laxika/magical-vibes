package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Permanent;

import java.util.Objects;
import java.util.UUID;

/**
 * A permanent phased, transformed, was turned face up or regenerated. None of these is a zone change (CR 702.26d).
 *
 * @param change       what happened to it
 * @param permanent    a copy of the permanent: as it was just before it phased out (CR 603.10b), and as it is
 *                     after the change otherwise
 * @param controllerId its controller
 * @param xValue       the X paid to turn it face up, or 0
 */
public record PermanentChangeEvent(PermanentChange change, Permanent permanent, UUID controllerId, int xValue)
        implements RulesEvent {

    public PermanentChangeEvent {
        Objects.requireNonNull(change, "change");
        Objects.requireNonNull(permanent, "permanent");
    }

    /** A change no X was paid for. */
    public PermanentChangeEvent(PermanentChange change, Permanent permanent, UUID controllerId) {
        this(change, permanent, controllerId, 0);
    }
}
