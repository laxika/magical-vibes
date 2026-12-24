package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;

import java.util.List;
import java.util.UUID;

/**
 * What the one mana payment of a spell is charged for (CR 601.2f, 601.2h): the price the cast pays with the mana of its
 * additional costs, and the changes to that total its announcement makes. {@code SpellCastingService} prices it, with
 * the cost changes of the game, both to tell how much convoke, improvise and delve may pay and to pay it.
 *
 * @param castFace                the face being cast under the physical card's identity (CR 712.8c)
 * @param castFaceDown            whether the spell is cast face down, priced by its face-down characteristics
 *                                (CR 708.4)
 * @param xValue                  the X announced, paid for each {X} the total cost has
 * @param convokeContributions    the mana the tapped convoke, improvise and waterbend sources pay, {@code null} for one
 *                                that pays only generic mana
 * @param phyrexianLifeCount      how many Phyrexian symbols the caster pays with life, or {@code null} to let the payment
 *                                choose
 * @param kicked                  whether the spell is kicked
 * @param kicker                  the kicker the caster pays, or {@code null} for a spell that isn't kicked
 * @param costReduction           the generic mana the targets, the sacrifices, the counters and the other objects its
 *                                caster chose take off the total cost
 * @param delvedMana              the generic mana of the total cost delve pays (CR 702.66a)
 * @param targetingTax            the generic mana the chosen targets add (CR 601.2f)
 * @param additionalGenericCost   the other generic mana added: for each target beyond the first and for waterbend
 * @param additionalManaCost      the mana of the additional costs, the kicker, buyback and splice among them
 * @param escalateManaSuffix      the mana of the chosen modes and of the repeated additional costs
 * @param collectEvidenceCostPaid whether the spell's collect evidence cost is paid
 * @param castTargetIds           the targets as the cast announced them, which the cost changes read
 * @param price                   the mana paid rather than the spell's mana cost, or {@code null} when it pays that
 * @param otherLifeOwed           the life the cast's other costs take, which this payment can't count on (CR 119.4)
 */
record SpellManaCharge(Card castFace, boolean castFaceDown, int xValue, List<ManaColor> convokeContributions,
                       Integer phyrexianLifeCount, boolean kicked, KickerEffect kicker, int costReduction,
                       int delvedMana, int targetingTax, int additionalGenericCost, String additionalManaCost,
                       String escalateManaSuffix, boolean collectEvidenceCostPaid, List<UUID> castTargetIds,
                       AlternativePrice price, int otherLifeOwed) {

    /**
     * The mana a cast pays rather than the spell's mana cost (CR 118.9).
     *
     * @param mana             that mana, "{0}" for a cost without any
     * @param genericReduction the generic mana that only this alternative cost is reduced by: emerge's, or a change to
     *                         dash or blitz costs; negative for an increase
     * @param sacrificedCost   the mana cost of the sacrificed permanent that is taken off the total cost (offering), or
     *                         {@code null}
     * @param treasureManaOnly whether only mana produced by Treasures may be spent
     */
    record AlternativePrice(String mana, int genericReduction, ManaCost sacrificedCost, boolean treasureManaOnly) {

        /** A price nothing but the cost changes of the game changes, or {@code null} for no {@code mana}. */
        static AlternativePrice of(String mana) {
            return mana == null ? null : new AlternativePrice(mana, 0, null, false);
        }
    }

    /** {@code castFace} cast for its mana cost, X {@code xValue}, with nothing announced that changes it. */
    static SpellManaCharge manaCostOf(Card castFace, int xValue, List<ManaColor> convokeContributions) {
        return new SpellManaCharge(castFace, false, xValue, convokeContributions, null, false, null, 0, 0, 0, 0, "", "",
                false, List.of(), null, 0);
    }

    SpellManaCharge {
        convokeContributions = convokeContributions == null ? List.of() : convokeContributions;
    }

    /** The spell as its costs see it: face down, with its face-down characteristics only. */
    Card spell() {
        return castFaceDown ? CastingPermissionService.faceDownSpellCharacteristics(castFace) : castFace;
    }

    /** The mana of every additional cost. */
    String additionalCostsMana() {
        return additionalManaCost + escalateManaSuffix;
    }

    SpellManaCharge withConvoke(List<ManaColor> contributions) {
        return new SpellManaCharge(castFace, castFaceDown, xValue, contributions, phyrexianLifeCount, kicked, kicker,
                costReduction, delvedMana, targetingTax, additionalGenericCost, additionalManaCost, escalateManaSuffix,
                collectEvidenceCostPaid, castTargetIds, price, otherLifeOwed);
    }

    /** This charge with {@code reduction} more generic mana taken off it. */
    SpellManaCharge reducedBy(int reduction) {
        return new SpellManaCharge(castFace, castFaceDown, xValue, convokeContributions, phyrexianLifeCount, kicked,
                kicker, costReduction + reduction, delvedMana, targetingTax, additionalGenericCost, additionalManaCost,
                escalateManaSuffix, collectEvidenceCostPaid, castTargetIds, price, otherLifeOwed);
    }

    SpellManaCharge withDelvedMana(int delved) {
        return new SpellManaCharge(castFace, castFaceDown, xValue, convokeContributions, phyrexianLifeCount, kicked,
                kicker, costReduction, delved, targetingTax, additionalGenericCost, additionalManaCost,
                escalateManaSuffix, collectEvidenceCostPaid, castTargetIds, price, otherLifeOwed);
    }

    SpellManaCharge withOtherLifeOwed(int life) {
        return new SpellManaCharge(castFace, castFaceDown, xValue, convokeContributions, phyrexianLifeCount, kicked,
                kicker, costReduction, delvedMana, targetingTax, additionalGenericCost, additionalManaCost,
                escalateManaSuffix, collectEvidenceCostPaid, castTargetIds, price, life);
    }
}
