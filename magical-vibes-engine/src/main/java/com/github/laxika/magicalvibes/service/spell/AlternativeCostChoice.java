package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;

import java.util.List;
import java.util.UUID;

/**
 * The alternative cost a cast pays (CR 601.2b, 118.9a) and what follows from it for the rest of the cast. Only one
 * alternative cost applies to a spell, so the one chosen rules out every other alternative route.
 *
 * @param chosenAlternativeCost               the alternative cost the cast pays, or null when it pays none
 * @param chosenAlternativeCostSource         where that cost comes from, or null
 * @param alternativeObjects                  the objects the cast names for that cost's parts
 * @param alternateCostSacrificePermanentIds  every permanent those parts name
 * @param payingUnprintedAlternativeCost      whether the cost is not printed on the card
 * @param choosingBattlefieldAlternativeCost  whether the cost replaces the mana cost in the spell's mana payment
 *                                            (a permanent's or a "next spell" permission's)
 * @param readsCardPrintedAlternativeCost     whether the card's own printed alternative cost may be the one paid
 * @param usingBestowCost                     whether the card is cast bestowed
 * @param usingGrantedProwl                   whether a granted prowl cost is paid
 * @param usingGrantedBlitz                   whether a granted blitz cost is paid
 * @param usingGrantedAlternateCast           whether a perpetual, granted evoke or granted web-slinging cost is paid
 * @param usingGrantedEvoke                   whether that cost is an evoke cost
 * @param usingGrantedFreerunning             whether a granted freerunning cost is paid
 * @param usingGrantedDiscardAlternativeCost  whether a granted discard cost is paid
 * @param collectEvidenceAlternativeCost      the granted collect evidence cost paid, or null
 * @param usingCollectEvidenceAlternativeCost whether a granted collect evidence cost is paid
 * @param alternativeCostDiscardHandCardIndex the hand card the granted discard cost discards, or null
 * @param usingAlternateCost                  whether the cast pays any alternative cost other than one its mana
 *                                            payment pays
 * @param paysOwnResolutionAlternativeCost    whether a resolution cast pays the card's own alternative cost
 * @param usingPrintedAlternativeCost         whether the card's own alternative cost is paid
 * @param paysCardsOwnAlternativeCost         whether the card's own alternative cost is paid, its graveyard cast
 *                                            cost included
 * @param usingWarpAlternativeCost            whether a granted warp cost is chosen; a battlefield alternative cost
 *                                            the total cost check picks later decides it again
 * @param grantedAlternativeCostPaid          whether an alternative cost not printed on the card is paid, bestow
 *                                            aside
 */
record AlternativeCostChoice(HandAlternativeCost chosenAlternativeCost,
                             HandAlternativeCost.Source chosenAlternativeCostSource,
                             SpellCastingService.AlternativeCostObjects alternativeObjects,
                             List<UUID> alternateCostSacrificePermanentIds, boolean payingUnprintedAlternativeCost,
                             boolean choosingBattlefieldAlternativeCost, boolean readsCardPrintedAlternativeCost,
                             boolean usingBestowCost, boolean usingGrantedProwl, boolean usingGrantedBlitz,
                             boolean usingGrantedAlternateCast, boolean usingGrantedEvoke,
                             boolean usingGrantedFreerunning, boolean usingGrantedDiscardAlternativeCost,
                             CollectEvidenceCost collectEvidenceAlternativeCost,
                             boolean usingCollectEvidenceAlternativeCost, Integer alternativeCostDiscardHandCardIndex,
                             boolean usingAlternateCost, boolean paysOwnResolutionAlternativeCost,
                             boolean usingPrintedAlternativeCost, boolean paysCardsOwnAlternativeCost,
                             boolean usingWarpAlternativeCost, boolean grantedAlternativeCostPaid) {
}
