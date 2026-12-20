package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The activation of a permanent's ability once its costs are chosen and paid (CR 602.2b, 601.2h), as
 * {@link AbilityActivationService} hands it to {@link ActivatedAbilityExecutionService#completeActivation} to be put
 * on the stack or, for a mana ability, resolved at once (CR 605.3b): the X and targets it was activated with, and what
 * its costs left for its effects to refer to.
 *
 * @param xValue                  the ability's X, including one its costs gave it ("X is the sacrificed creature's
 *                                power")
 * @param targetId                its one target, or {@code null}
 * @param targetZone              the zone of that target, or {@code null} for a permanent or player
 * @param targetIds               its targets when it has several, or {@code null}
 * @param damageAssignments       the damage it divides among its targets, or {@code null}
 * @param nonTargeting            whether it targets nothing, so it isn't checked for illegal targets as it resolves
 *                                (CR 608.2b)
 * @param chosenCostPermanentIds  the permanents its costs chose that its effects refer to
 * @param sacrificedCardIds       the cards of the permanents its "any number" sacrifice cost sacrificed
 * @param discardedCardSnapshot   the card a random discard cost discarded, or {@code null}
 * @param exiledCostCardSnapshot  the card an exile cost exiled, or {@code null}
 * @param exiledCardIds           the cards graveyard exile costs exiled that its effects track
 */
public record PaidActivation(int xValue, UUID targetId, Zone targetZone, List<UUID> targetIds,
                             Map<UUID, Integer> damageAssignments, boolean nonTargeting,
                             List<UUID> chosenCostPermanentIds, List<UUID> sacrificedCardIds,
                             Card discardedCardSnapshot, Card exiledCostCardSnapshot, List<UUID> exiledCardIds) {

    /** Null cost lists become empty, so a completion never reads {@code null} for what its costs left. */
    public PaidActivation {
        chosenCostPermanentIds = chosenCostPermanentIds == null ? List.of() : chosenCostPermanentIds;
        sacrificedCardIds = sacrificedCardIds == null ? List.of() : sacrificedCardIds;
        exiledCardIds = exiledCardIds == null ? List.of() : exiledCardIds;
    }
}
