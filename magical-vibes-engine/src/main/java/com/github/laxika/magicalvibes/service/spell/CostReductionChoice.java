package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForCostReductionEffect;

import java.util.List;
import java.util.UUID;

/**
 * The optional additional cost a cast pays to reduce its own cost: the creatures it sacrifices (Torgaar) or the
 * permanents it removes counters from (Hierophant Bio-Titan), named under the cast's additional-cost part.
 *
 * @param costReductionSacrificeIds         the permanents the cast names for the reduction
 * @param sacrificeReductionFace            the face whose sacrifice-for-cost-reduction applies: a modal double-faced
 *                                          card's back when that face is cast
 * @param hasSacrificeForCostReduction      whether the cast sacrifices creatures to reduce its cost
 * @param counterCostReductionEffect        the card's remove-counters-for-cost-reduction effect, or null
 * @param hasCounterRemovalForCostReduction whether the cast removes counters to reduce its cost
 * @param hasCostReduction                  whether the cast reduces its cost either way
 */
record CostReductionChoice(List<UUID> costReductionSacrificeIds, Card sacrificeReductionFace,
                           boolean hasSacrificeForCostReduction,
                           RemoveCountersForCostReductionEffect counterCostReductionEffect,
                           boolean hasCounterRemovalForCostReduction, boolean hasCostReduction) {
}
