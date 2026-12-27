package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.Zone;

/**
 * The source permanent entered the battlefield from the given zone. {@code fromControllersZone}
 * additionally requires that zone to be the ability controller's own graveyard or library, {@code played} that it
 * was played from there as a land rather than put onto the battlefield ("if it was played from your hand").
 */
public record EnteredFromZone(Zone sourceZone, boolean fromControllersZone, boolean played)
        implements CastCondition, EntryFactCondition {

    public EnteredFromZone(Zone sourceZone) {
        this(sourceZone, false);
    }

    public EnteredFromZone(Zone sourceZone, boolean fromControllersZone) {
        this(sourceZone, fromControllersZone, false);
    }

    /** "If it was played from [zone]", of a land. */
    public static EnteredFromZone playedFrom(Zone sourceZone) {
        return new EnteredFromZone(sourceZone, false, true);
    }

    @Override
    public String conditionName() {
        return (played ? "played from " : "entered from ") + sourceZone.name().toLowerCase();
    }

    @Override
    public String conditionNotMetReason() {
        return (played ? "permanent was not played from " : "permanent did not enter from ")
                + sourceZone.name().toLowerCase();
    }
}
