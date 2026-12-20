package com.github.laxika.magicalvibes.service.spell;

import java.util.UUID;

/**
 * What the total-cost check of a cast learns once it knows the spell's total cost can be paid (CR 601.2f): the
 * extra costs and reductions the payment applies and the alternative cost it picked.
 *
 * @param targetingLifeTax                     the life the spell's targets make its caster pay
 * @param selectedDelveReduction               the generic mana delve's chosen graveyard exiles pay
 * @param exileFromHandCostReduction           the generic mana the cards exiled from hand for the spell's own cost
 *                                             reduce its cost by
 * @param exileFromGraveyardCostReduction      the generic mana the cards exiled from graveyard for the spell's own
 *                                             cost reduce its cost by
 * @param tapCreaturesCostReduction            the generic mana the creatures tapped for the spell's own cost or for
 *                                             harmonize reduce its cost by
 * @param sneakAttackTargetId                  the player or planeswalker a creature cast with sneak attacks, or null
 * @param chosenBattlefieldAlternativeManaCost the mana cost of the battlefield, named or free-play alternative cost
 *                                             the cast pays instead of its mana cost, or null
 * @param usingWarpAlternativeCost             whether the cast pays its warp cost
 */
record TotalCost(int targetingLifeTax, int selectedDelveReduction, int exileFromHandCostReduction,
                 int exileFromGraveyardCostReduction, int tapCreaturesCostReduction, UUID sneakAttackTargetId,
                 String chosenBattlefieldAlternativeManaCost, boolean usingWarpAlternativeCost) {
}
