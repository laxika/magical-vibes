package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.ManaColor;

import java.util.List;

/**
 * What tapping the caster's permanents for convoke or improvise pays toward a spell's total cost (CR 601.2h), and the
 * part of that cost read from its targets before those permanents were tapped.
 *
 * @param convokeContributions           the mana the tapped convoke or improvise sources pay, one color each
 * @param kickerManaFoldedIntoSpellCost  whether the kicker mana is paid with the spell's mana cost: always but for a
 *                                       kicker with {X} and beside an alternative cost
 * @param buybackManaFoldedIntoSpellCost the buyback mana, with the changes to buyback costs, paid with the spell's
 *                                       mana cost, or empty beside an alternative cost
 * @param targetBasedCostReduction       the generic mana the chosen targets take off the total cost, locked in before
 *                                       any of it is paid (CR 601.2f)
 */
record Assistance(List<ManaColor> convokeContributions, boolean kickerManaFoldedIntoSpellCost,
                  String buybackManaFoldedIntoSpellCost, int targetBasedCostReduction) {
}
