package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A battlefield activated ability suspended waiting for its forage cost's payment to be chosen: a Food to sacrifice or
 * three cards of its controller's graveyard to exile.
 *
 * @param forageSacrificeFood selected forage payment: true for Food, false for three graveyard
 *                            cards, or null before a payment alternative has been chosen
 */
public record PendingAbilityActivation(UUID sourcePermanentId, int abilityIndex, int xValue,
                                       UUID targetId, Zone targetZone,
                                       List<UUID> targetIds, Map<UUID, Integer> damageAssignments,
                                       Boolean forageSacrificeFood) {

    public PendingAbilityActivation {
        targetIds = targetIds != null ? List.copyOf(targetIds) : List.of();
        damageAssignments = damageAssignments != null ? Map.copyOf(damageAssignments) : Map.of();
    }
}
