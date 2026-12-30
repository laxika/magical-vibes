package com.github.laxika.magicalvibes.model;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * "Sacrifice the creature when you lose control of [this creature]" (Seraph, Krovikan Vampire): the creatures one such
 * source returned.
 *
 * @param playerId         "you", the controller of the ability that returned them, the one player whose loss of control
 *                         of the source sacrifices them
 * @param sourceController the player who controlled the source when it was last looked at
 * @param creatureIds      the permanents returned
 */
public record ControlLossSacrifice(UUID playerId, UUID sourceController, Set<UUID> creatureIds) {

    public ControlLossSacrifice {
        creatureIds = Set.copyOf(creatureIds);
    }

    /** These creatures and {@code more} returned ones. */
    public ControlLossSacrifice with(Set<UUID> more) {
        Set<UUID> all = new HashSet<>(creatureIds);
        all.addAll(more);
        return new ControlLossSacrifice(playerId, sourceController, all);
    }
}
