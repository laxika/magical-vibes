package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.AlternativeCostKind;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;

import java.util.List;
import java.util.UUID;

/**
 * What a cast chose and paid (CR 601.2b-h), fixed as it was cast, for {@code SpellCastingService.stampCast} to put on
 * its spell. A permanent spell is stamped at once, before it goes on the stack. An instant or sorcery is stamped once
 * it is on the stack, which may be later, after its caster has answered the graveyard target choice the cast stopped
 * for; so its stamps keep their own copies of the lists they hold.
 *
 * <p>Some values are only stamped on one kind of spell ({@code stampCast} says which); they are still filled for both.
 *
 * @param card                                 the spell's card, as it is cast
 * @param playerId                             its caster
 * @param permanentSpell                       whether it is a permanent spell rather than an instant or sorcery
 * @param targetIds                            the targets it chose
 * @param convokeCreatureIds                   the creatures that convoked it
 * @param repeatedAdditionalCosts              the additional costs it paid more than once (multikicker, ...)
 * @param physicalSourceCard                   the physical card it was cast from
 * @param printedHandCard                      the printed card in hand, when it was cast as a static-effect copy
 * @param castSourceZone                       the zone it was cast from
 * @param sourceUse                            the permission or source it was cast through, or {@code null}
 * @param adventure                            whether it was cast as an Adventure
 * @param kicked                               whether its caster announced kicker
 * @param kickerAnnounced                      whether it was kicked and has a kicker
 * @param buybackAnnounced                     whether its buyback was announced and it has one
 * @param overloaded                           whether it was cast for its overload cost
 * @param giftPromised                         whether its gift was promised
 * @param beholdChosenSubtype                  the creature type a behold cost named, or {@code null}
 * @param chosenCreatureType                   the creature type chosen as it was cast, or {@code null}
 * @param additionalCostPayment                what its additional costs paid
 * @param additionalCosts                      its additional costs
 * @param paymentCostSelection                 the objects its costs were paid with
 * @param beholdPowerSnapshot                  the power of what it beheld, or {@code null}
 * @param extraTargetCount                     how many targets it chose past its first
 * @param modalModeCount                       how many modes it chose, or {@code null} when it isn't modal
 * @param castModalBackFace                    whether it was cast as a double-faced card's back face
 * @param waterbendCostPaid                    whether its waterbend cost was paid
 * @param chosenObject                         the creature or warped card a cost chose, or {@code null}
 * @param beholdPayment                        the card beheld and exiled for its cost, or {@code null}
 * @param phyrexianManaPaidWithLife            how many phyrexian mana symbols were paid with life
 * @param alternateCostSacrificedToughness     the total toughness its alternative cost sacrificed
 * @param webSlingingReturnedCreatureManaValue the mana value of the creature returned for web-slinging, or
 *                                             {@code null}
 * @param alternateCostPaid                    whether it paid an alternative cost, its own resolution one included
 * @param usingAlternateCost                   whether it paid an alternative cost other than its own resolution one
 * @param grantedAlternativeCostPaid           whether the alternative cost it paid was granted
 * @param payingUnprintedAlternativeCost       whether the alternative cost it paid isn't printed on the card
 * @param usingBestowCost                      whether it was cast bestowed
 * @param usingGrantedBlitz                    whether it was cast for a granted blitz cost
 * @param usingCollectEvidenceAlternativeCost  whether it was cast by collecting evidence instead of its cost
 * @param chosenAlternativeCost                the alternative cost its caster chose, or {@code null}
 * @param alternateHandCast                    the card's alternate cast option it used, or {@code null}
 * @param alternativeCostKind                  the kind of alternative cost it paid, or {@code null}
 * @param bestowOriginalCard                   the card as it was before it became a bestowed Aura
 * @param castingFaceDown                      whether it was cast face down
 * @param physicalHandCard                     the card in hand it was cast from
 * @param sneakAttackTargetId                  the player or planeswalker a creature cast with sneak attacks, or
 *                                             {@code null}
 * @param usingWarpAlternativeCost             whether it was cast for a warp cost
 * @param paidEnterCounters                    the additional +1/+1 counters its paid additional costs have its
 *                                             permanent enter with (Chorus of the Conclave)
 * @param conspireCopies                       how many of its conspire abilities it paid, each copying it
 * @param casualtyCopies                       how many of its granted casualty abilities it paid, each copying it
 */
record CastStamps(Card card, UUID playerId, boolean permanentSpell, List<UUID> targetIds,
                  List<UUID> convokeCreatureIds, List<String> repeatedAdditionalCosts, Card physicalSourceCard,
                  Card printedHandCard, Zone castSourceZone, SpellCastingService.SourceCastUse sourceUse,
                  boolean adventure, boolean kicked, boolean kickerAnnounced, boolean buybackAnnounced,
                  boolean overloaded, boolean giftPromised, CardSubtype beholdChosenSubtype,
                  CardSubtype chosenCreatureType, SpellCastingService.AdditionalCostPayment additionalCostPayment,
                  AdditionalSpellCostService.ExtractedCosts additionalCosts,
                  AdditionalSpellCostService.CostSelection paymentCostSelection,
                  SpellCastingService.BeholdPowerSnapshot beholdPowerSnapshot, int extraTargetCount,
                  Integer modalModeCount, boolean castModalBackFace, boolean waterbendCostPaid,
                  AdditionalSpellCostService.ChosenCreatureOrWarpedCard chosenObject,
                  SpellCastingService.BeheldCardPayment beholdPayment, int phyrexianManaPaidWithLife,
                  int alternateCostSacrificedToughness, Integer webSlingingReturnedCreatureManaValue,
                  boolean alternateCostPaid, boolean usingAlternateCost, boolean grantedAlternativeCostPaid,
                  boolean payingUnprintedAlternativeCost, boolean usingBestowCost, boolean usingGrantedBlitz,
                  boolean usingCollectEvidenceAlternativeCost, HandAlternativeCost chosenAlternativeCost,
                  AlternateHandCast alternateHandCast, AlternativeCostKind alternativeCostKind,
                  Card bestowOriginalCard, boolean castingFaceDown, Card physicalHandCard, UUID sneakAttackTargetId,
                  boolean usingWarpAlternativeCost, int paidEnterCounters, int conspireCopies, int casualtyCopies) {

    CastStamps {
        if (!permanentSpell) {
            targetIds = List.copyOf(targetIds);
            convokeCreatureIds = convokeCreatureIds == null ? null : List.copyOf(convokeCreatureIds);
            repeatedAdditionalCosts = List.copyOf(repeatedAdditionalCosts);
        }
    }

    /**
     * The stamps of the cast {@code ctx} describes, read from what its phases chose and paid. {@code targetIds} are
     * the targets it ended up with.
     */
    static CastStamps of(CastContext ctx, CastOrigin origin, AlternativeCostChoice alternative, CastFaceChoice face,
                         PreparedSpell prepared, SpellChoices choices, List<UUID> targetIds, TotalCost totalCost,
                         Prepayment prepayment, CastPayment payment, boolean permanentSpell) {
        List<UUID> convokeCreatureIds = ctx.convokeCreatureIds() == null ? List.of() : ctx.convokeCreatureIds();
        return new CastStamps(prepared.card(), ctx.player().getId(), permanentSpell, targetIds, convokeCreatureIds,
                choices.repeatedAdditionalCosts(), origin.physicalSourceCard(), origin.printedHandCard(),
                origin.castSourceZone(), face.sourceUse(), ctx.adventure(), ctx.kicked(),
                ctx.kicked() && payment.kickerEffect() != null, ctx.buyback() && prepayment.buybackEffect() != null,
                ctx.overloaded(), ctx.giftPromised(), ctx.beholdChosenSubtype(), ctx.chosenCreatureType(),
                payment.additionalCostPayment(), choices.additionalCosts(), prepayment.paymentCostSelection(),
                choices.beholdPowerSnapshot(), choices.extraTargetCount(),
                choices.modalModeCount(), choices.castModalBackFace(), payment.waterbendCostPaid(),
                payment.chosenObject(), payment.beholdPayment(), payment.phyrexianManaPaidWithLife(),
                payment.alternateCostSacrificedToughness(), payment.webSlingingReturnedCreatureManaValue(),
                alternative.usingAlternateCost() || alternative.paysOwnResolutionAlternativeCost(),
                alternative.usingAlternateCost(), alternative.grantedAlternativeCostPaid(),
                alternative.payingUnprintedAlternativeCost(), alternative.usingBestowCost(),
                alternative.usingGrantedBlitz(), alternative.usingCollectEvidenceAlternativeCost(),
                alternative.chosenAlternativeCost(), prepared.alternateHandCast(), prepared.alternativeCostKind(),
                prepared.bestowOriginalCard(), face.castingFaceDown(), face.physicalHandCard(),
                totalCost.sneakAttackTargetId(), totalCost.usingWarpAlternativeCost(), paidEnterCounters(choices),
                // Each conspire cost taps two creatures (CR 702.78a).
                ctx.conspireCreatureIds() == null ? 0 : ctx.conspireCreatureIds().size() / 2,
                payment.casualtyCopies());
    }

    /** One counter for each {1} paid "for any amount of mana" as the creature spell was cast. */
    private static int paidEnterCounters(SpellChoices choices) {
        return choices.hasCreatureSpellAdditionalCountersCost() && choices.repeatedAdditionalCosts() != null
                ? (int) choices.repeatedAdditionalCosts().stream().filter("{1}"::equals).count() : 0;
    }
}
