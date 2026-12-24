package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;

import java.util.List;

/**
 * What paying a spell's total cost (CR 601.2h) leaves for its stack entry and its stamps.
 * {@code SpellCastingService.payTotalCost} fills it for both kinds of spell; the components only a permanent spell's
 * payment produces are {@code null} or 0 for an instant or sorcery.
 *
 * @param additionalCostPayment               what the additional costs paid: the sacrificed, exiled, tapped and
 *                                            delved objects, casualty, and the X an additional cost may set
 * @param kickerEffect                        the card's kicker, or {@code null} if it has none (looked up whether or
 *                                            not the spell is kicked)
 * @param waterbendCostPaid                   whether the spell's waterbend cost was paid
 * @param chosenObject                        the creature or warped card a "choose a creature or warped card" cost
 *                                            chose, or {@code null}
 * @param beholdPayment                       the card beheld and exiled for a behold-and-exile cost; permanent spells
 *                                            only, {@code null} for an instant or sorcery
 * @param phyrexianManaPaidWithLife           how many phyrexian mana symbols were paid with life; permanent spells
 *                                            only, 0 for an instant or sorcery
 * @param alternateCostSacrificedToughness    the total toughness sacrificed for an alternative cost; permanent spells
 *                                            only, 0 for an instant or sorcery
 * @param webSlingingReturnedCreatureManaValue the mana value of the creature returned for web-slinging, or
 *                                            {@code null}
 * @param xOnStack                            the X the stack entry carries: the announced X, replaced by an
 *                                            additional cost's X (instants and sorceries only), the converge count or
 *                                            the mana spent where the card reads them
 * @param convokeContributions                the mana the convoke or improvise sources paid, plus the mana a
 *                                            waterbend cost's tapped permanents paid
 * @param casualtyCopies                      how many granted casualty abilities were paid, each copying the spell
 */
record CastPayment(SpellCastingService.AdditionalCostPayment additionalCostPayment, KickerEffect kickerEffect,
                   boolean waterbendCostPaid, AdditionalSpellCostService.ChosenCreatureOrWarpedCard chosenObject,
                   SpellCastingService.BeheldCardPayment beholdPayment, int phyrexianManaPaidWithLife,
                   int alternateCostSacrificedToughness, Integer webSlingingReturnedCreatureManaValue, int xOnStack,
                   List<ManaColor> convokeContributions, int casualtyCopies) {
}
