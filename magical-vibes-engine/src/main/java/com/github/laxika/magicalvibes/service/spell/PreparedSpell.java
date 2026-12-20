package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.AlternativeCostKind;
import com.github.laxika.magicalvibes.model.Card;

import java.util.List;

/**
 * The card a cast puts on the stack, worked out once its face and alternative cost are chosen.
 *
 * @param hand                 the live list of the casting zone's cards, which the card leaves when it is paid for
 * @param bestowOriginalCard   the card as it was before its bestowed Aura copy was made, or null
 * @param preparedCard         the runtime copy the cast prepares: bestowed, prototyped, evoked, spliced onto or modal
 * @param playingModalBackLand whether the cast plays a modal double-faced card's back face land
 * @param card                 the spell itself: the prepared card or the face of it the cast puts on the stack
 * @param printedManaCost      the spell's printed mana cost
 * @param alternateHandCast    the hand-cast option whose cost the cast may pay instead of the mana cost, or null
 * @param castUsingWebSlinging whether the cast uses web-slinging, the card's own or a granted one
 * @param alternativeCostKind  the kind of alternative cost the stack entry remembers (blitz, dash), or null
 * @param effectiveXValue      the cast's X once the spell's own cast-time X rules apply
 */
record PreparedSpell(List<Card> hand, Card bestowOriginalCard, Card preparedCard, boolean playingModalBackLand,
                     Card card, String printedManaCost, AlternateHandCast alternateHandCast,
                     boolean castUsingWebSlinging, AlternativeCostKind alternativeCostKind, int effectiveXValue) {
}
