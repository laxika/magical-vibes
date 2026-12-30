package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.service.cost.CostObjects;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The activation of a permanent's ability once every cost is chosen and checked and its mana is paid (CR 602.2b,
 * 601.2h), as {@link AbilityActivationService} hands it to {@link ActivatedAbilityExecutionService#completeActivation}
 * to pay its other costs and be put on the stack or, for a mana ability, resolved at once (CR 605.3b): the X and
 * targets it was activated with, the costs left to pay with the objects chosen for them, and what the costs its route
 * paid itself left for its effects to refer to.
 *
 * @param xValue                 the ability's X, including one its chosen objects gave it ("X is the sacrificed
 *                               creature's power")
 * @param targetId               its one target, or {@code null}
 * @param targetZone             the zone of that target, or {@code null} for a permanent or player
 * @param targetIds              its targets when it has several, or {@code null}
 * @param damageAssignments      the damage it divides among its targets, or {@code null}
 * @param nonTargeting           whether it targets nothing, so it isn't checked for illegal targets as it resolves
 *                               (CR 608.2b)
 * @param chosenCostPermanentIds the permanents its costs chose that its effects refer to
 * @param costs                  the costs the completion pays through their handlers
 *                               ({@link ActivationCosts#pay}): the ability's own in order, then those permanents
 *                               impose on it
 * @param costObjects            the objects chosen for each of {@code costs}, at the same position; none for a cost
 *                               that takes what the ability names for it itself (its source, its granter)
 * @param exiledCostCardSnapshot the card of a permanent exiled for a cost that tracks it, or {@code null}
 * @param manaSpent              the mana spent on it
 * @param resolutionCountKey     which of the permanent's abilities it is, for one that counts its own resolutions
 *                               ({@code StackEntry.getResolutionCountKey()}), else {@code null}
 */
public record PaidActivation(int xValue, UUID targetId, Zone targetZone, List<UUID> targetIds,
                             Map<UUID, Integer> damageAssignments, boolean nonTargeting,
                             List<UUID> chosenCostPermanentIds, List<CostEffect> costs, List<CostObjects> costObjects,
                             Card exiledCostCardSnapshot, ManaPayment manaSpent, String resolutionCountKey) {

    /** An activation of an ability that doesn't count its resolutions. */
    public PaidActivation(int xValue, UUID targetId, Zone targetZone, List<UUID> targetIds,
                          Map<UUID, Integer> damageAssignments, boolean nonTargeting,
                          List<UUID> chosenCostPermanentIds, List<CostEffect> costs, List<CostObjects> costObjects,
                          Card exiledCostCardSnapshot, ManaPayment manaSpent) {
        this(xValue, targetId, targetZone, targetIds, damageAssignments, nonTargeting, chosenCostPermanentIds, costs,
                costObjects, exiledCostCardSnapshot, manaSpent, null);
    }

    /** This activation, of the ability its source counts the resolutions of under {@code key}. */
    public PaidActivation withResolutionCountKey(String key) {
        return key == null ? this : new PaidActivation(xValue, targetId, targetZone, targetIds, damageAssignments,
                nonTargeting, chosenCostPermanentIds, costs, costObjects, exiledCostCardSnapshot, manaSpent,
                key);
    }

    /** The permanents chosen for the costs that tap chosen permanents ("Tap an untapped Merfolk you control"). */
    public Set<UUID> tappedPermanentIds() {
        Set<UUID> tapped = new LinkedHashSet<>();
        for (int part = 0; part < costs.size(); part++) {
            if (costs.get(part) instanceof TapMultiplePermanentsCost) {
                tapped.addAll(costObjects.get(part).permanentIds());
            }
        }
        return tapped;
    }

    /** Null lists become empty; every cost has its objects, none when they aren't given. */
    public PaidActivation {
        chosenCostPermanentIds = chosenCostPermanentIds == null ? List.of() : chosenCostPermanentIds;
        costs = costs == null ? List.of() : List.copyOf(costs);
        if (costObjects == null) {
            costObjects = java.util.Collections.nCopies(costs.size(), CostObjects.NONE);
        }
        if (costObjects.size() != costs.size()) {
            throw new IllegalArgumentException("Each cost needs its objects");
        }
        costObjects = List.copyOf(costObjects);
    }
}
