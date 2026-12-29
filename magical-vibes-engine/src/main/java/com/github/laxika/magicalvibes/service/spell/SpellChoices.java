package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;

import java.util.List;
import java.util.UUID;

/**
 * The modes and additional costs a cast announces (CR 601.2b), worked out once its card is prepared and before its
 * targets are shaped.
 *
 * @param extraTargetCount                       the announced targets beyond the first
 * @param perTargetCost                          the generic mana the spell costs more for its targets beyond the first
 * @param hasXCost                               whether the spell's mana cost has {X}
 * @param perTargetManaCost                      the mana the spell's cost repeats for each target beyond the first
 * @param filteredSpellEffects                   the spell's effects with the chosen modes unwrapped, the spliced
 *                                               effects appended and the alternative-cost and overload branches chosen
 * @param additionalCosts                        the spell's additional costs, extracted for the chosen modes and
 *                                               alternative
 * @param casualtyValues                         the casualty values the request pays, one per casualty creature
 * @param casualtyCreatureIds                    the creatures sacrificed for casualty
 * @param pendingSpliceCosts                     the splice abilities of the cards spliced onto the spell
 * @param spliceCosts                            the splice costs of those cards with the permanents that pay them
 * @param repeatedAdditionalCosts                the repetitions of a repeatable cost still to pay, empty once
 *                                               multikicker's payments are bound to the extra targets
 * @param escalateManaSuffix                     the mana added for tiered, escalate, repeated, spree and unpaid behold
 *                                               costs
 * @param costSelection                          the objects the request names for the spell's additional costs
 * @param collectEvidenceCostPaid                whether the cast pays its collect evidence cost
 * @param teamworkCostPaid                       whether the cast pays its teamwork cost
 * @param beholdPowerSnapshot                    the power of the creature the cast beholds, as it was announced
 * @param wasModal                               whether its caster chose modes, the halves of a split card and the faces
 *                                               of a modal double-faced card included
 * @param modeEncoding                           the announced X before the modes were unwrapped, which encodes them
 * @param modalModeCount                         how many modes were chosen, or {@code null} when the spell isn't modal
 * @param preservePrintedModeManaCost            whether a chosen mode with its own cost restores the printed cost
 * @param targetIds                              the announced targets, prefixed by the targets damage is divided among
 *                                               when the spell has more target groups
 * @param dividedDamageTargetGroupSizes          the sizes of the divided-damage and other target groups, or empty
 * @param castModalBackFace                      whether the cast casts a modal or transformed back face
 * @param castFace                               the face being cast, under the card's identity
 * @param effectiveXValue                        the cast's final X
 */
record SpellChoices(int extraTargetCount, int perTargetCost, boolean hasXCost, String perTargetManaCost,
                    List<CardEffect> filteredSpellEffects, boolean hasCreatureSpellAdditionalCountersCost,
                    AdditionalSpellCostService.ExtractedCosts additionalCosts, List<Integer> casualtyValues,
                    List<UUID> casualtyCreatureIds, List<SpliceEffect> pendingSpliceCosts,
                    List<ChosenCost> spliceCosts, List<String> repeatedAdditionalCosts, String escalateManaSuffix,
                    AdditionalSpellCostService.CostSelection costSelection, boolean collectEvidenceCostPaid,
                    boolean teamworkCostPaid, SpellCastingService.BeholdPowerSnapshot beholdPowerSnapshot,
                    boolean wasModal, int modeEncoding, Integer modalModeCount, boolean preservePrintedModeManaCost,
                    List<UUID> targetIds, List<Integer> dividedDamageTargetGroupSizes, boolean castModalBackFace,
                    Card castFace, int effectiveXValue) {
}
