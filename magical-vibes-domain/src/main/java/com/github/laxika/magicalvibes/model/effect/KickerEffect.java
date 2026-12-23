package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Static effect declaring that a spell has kicker — an optional additional cost
 * that can be paid when casting.
 *
 * <p>The kicker cost can be a mana cost, a life payment, a sacrifice cost, a tap cost, a
 * return-to-hand cost, or a forage.
 *
 * @param cost the mana cost string for the kicker (e.g. "{4}", "{1}{G}"), or null if kicker has no mana cost
 * @param sacrificePredicate if non-null, the kicker requires sacrificing a permanent matching this predicate
 * @param sacrificeDescription human-readable description of the sacrifice cost (e.g. "an artifact or Goblin")
 * @param tapPredicate if non-null, the kicker requires tapping an untapped permanent matching this predicate
 * @param tapDescription human-readable description of the tap cost (e.g. "an untapped Vampire")
 * @param returnPredicate if non-null, the kicker requires returning a permanent matching this predicate
 * @param returnDescription human-readable description of the return cost (e.g. "a creature")
 * @param discardPredicate if non-null, the kicker requires discarding a card matching this predicate
 * @param discardDescription human-readable description of the discard cost (e.g. "a creature")
 * @param lifeCost the life payment for a life-only kicker, or null when the kicker does not pay life
 * @param xColorRestrictions colors that may be spent on a kicker X cost
 * @param xUsesEachColorAtMostOnce whether each restricted color may pay at most one X
 * @param forageCost the forage cost for a forage kicker, or null otherwise
 * @param countsAsKicker whether this optional cost is a kicker cost, so that paying it kicks the spell (CR 702.33d):
 *                       {@code false} for bargain and offspring, whose payment the {@code Kicked} condition reads too
 * @param assist whether this is an assist kicker: another player may pay any of its generic mana (CR 702.132a)
 */
public record KickerEffect(String cost, PermanentPredicate sacrificePredicate, String sacrificeDescription,
                           PermanentPredicate tapPredicate, String tapDescription,
                           PermanentPredicate returnPredicate, String returnDescription,
                           CardPredicate discardPredicate, String discardDescription,
                           int sacrificeCount, PayLifeCost lifeCost,
                           Set<ManaColor> xColorRestrictions, boolean xUsesEachColorAtMostOnce,
                           ForageCost forageCost, boolean countsAsKicker, boolean assist) implements CardEffect {

    /** Kicker functions while the spell with kicker is on the stack (CR 702.33a). */
    @Override
    public AbilityZones staticAbilityZones() {
        return AbilityZones.STACK;
    }

    public KickerEffect(String cost, PermanentPredicate sacrificePredicate, String sacrificeDescription,
                        PermanentPredicate tapPredicate, String tapDescription,
                        PermanentPredicate returnPredicate, String returnDescription,
                        CardPredicate discardPredicate, String discardDescription,
                        int sacrificeCount, PayLifeCost lifeCost,
                        Set<ManaColor> xColorRestrictions, boolean xUsesEachColorAtMostOnce,
                        ForageCost forageCost) {
        this(cost, sacrificePredicate, sacrificeDescription, tapPredicate, tapDescription,
                returnPredicate, returnDescription, discardPredicate, discardDescription, sacrificeCount,
                lifeCost, xColorRestrictions, xUsesEachColorAtMostOnce, forageCost, true);
    }

    /** Compatibility constructor for costs only their caster pays. */
    public KickerEffect(String cost, PermanentPredicate sacrificePredicate, String sacrificeDescription,
                        PermanentPredicate tapPredicate, String tapDescription,
                        PermanentPredicate returnPredicate, String returnDescription,
                        CardPredicate discardPredicate, String discardDescription,
                        int sacrificeCount, PayLifeCost lifeCost,
                        Set<ManaColor> xColorRestrictions, boolean xUsesEachColorAtMostOnce,
                        ForageCost forageCost, boolean countsAsKicker) {
        this(cost, sacrificePredicate, sacrificeDescription, tapPredicate, tapDescription,
                returnPredicate, returnDescription, discardPredicate, discardDescription, sacrificeCount,
                lifeCost, xColorRestrictions, xUsesEachColorAtMostOnce, forageCost, countsAsKicker, false);
    }

    /** An assist kicker: kicker {@code cost} whose generic mana one other player may help pay (CR 702.132a). */
    public static KickerEffect assist(String cost) {
        return new KickerEffect(cost, null, null, null, null, null, null, null, null, 0, null, null, false, null,
                true, true);
    }

    /** An optional additional mana cost whose paid state can gate entry effects without being kicker. */
    public KickerEffect(String cost, boolean countsAsKicker) {
        this(cost, null, null, null, null, null, null, null, null, 0, null, null, false, null,
                countsAsKicker);
    }

    public KickerEffect {
        xColorRestrictions = xColorRestrictions == null || xColorRestrictions.isEmpty()
                ? Set.of() : Set.copyOf(xColorRestrictions);
    }

    /** Compatibility constructor for kicker costs without a return-to-hand component. */
    public KickerEffect(String cost, PermanentPredicate sacrificePredicate, String sacrificeDescription,
                        PermanentPredicate tapPredicate, String tapDescription) {
        this(cost, sacrificePredicate, sacrificeDescription, tapPredicate, tapDescription, null, null, null, null,
                sacrificePredicate == null ? 0 : 1, null, null, false, null);
    }

    /** Convenience constructor for mana-only kicker costs. */
    public KickerEffect(String cost) {
        this(cost, null, null, null, null, null, null, null, null, 0, null, null, false, null);
    }

    /** Convenience constructor for sacrifice-only kicker costs (no mana). */
    public KickerEffect(PermanentPredicate sacrificePredicate, String sacrificeDescription) {
        this(null, sacrificePredicate, sacrificeDescription, null, null, null, null, null, null,
                sacrificePredicate == null ? 0 : 1, null, null, false, null);
    }

    /** Convenience constructor for mana and sacrifice kicker costs. */
    public KickerEffect(String cost, PermanentPredicate sacrificePredicate, String sacrificeDescription) {
        this(cost, sacrificePredicate, sacrificeDescription, null, null, null, null, null, null,
                sacrificePredicate == null ? 0 : 1, null, null, false, null);
    }

    /** Convenience constructor for a fixed-count sacrifice kicker. */
    public KickerEffect(int sacrificeCount, PermanentPredicate sacrificePredicate, String sacrificeDescription) {
        this(null, sacrificePredicate, sacrificeDescription, null, null, null, null, null, null, sacrificeCount, null,
                null, false, null);
    }

    /** Convenience constructor for a mana and fixed-count sacrifice kicker. */
    public KickerEffect(String cost, int sacrificeCount, PermanentPredicate sacrificePredicate,
                        String sacrificeDescription) {
        this(cost, sacrificePredicate, sacrificeDescription, null, null, null, null, null, null, sacrificeCount, null,
                null, false, null);
    }

    /** Convenience constructor for a life-only kicker cost. */
    public KickerEffect(PayLifeCost lifeCost) {
        this(null, null, null, null, null, null, null, null, null, 0, lifeCost, null, false, null);
    }

    /** Convenience constructor for a tap-only kicker cost (no mana). */
    public static KickerEffect tap(PermanentPredicate tapPredicate, String tapDescription) {
        return new KickerEffect(null, null, null, tapPredicate, tapDescription, null, null, null, null, 0, null,
                null, false, null);
    }

    /** Convenience factory for a kicker that returns a matching permanent to its owner's hand. */
    public static KickerEffect returning(PermanentPredicate returnPredicate, String returnDescription) {
        return new KickerEffect(null, null, null, null, null, returnPredicate, returnDescription, null, null, 0, null,
                null, false, null);
    }

    /** Convenience factory for a kicker that discards a matching card. */
    public static KickerEffect discarding(String cost, CardPredicate discardPredicate, String discardDescription) {
        return new KickerEffect(cost, null, null, null, null, null, null, discardPredicate, discardDescription, 0,
                null, null, false, null);
    }

    /** Kicker X paid with colored mana, with no color usable more than once. */
    public static KickerEffect distinctColoredX() {
        return new KickerEffect("{X}", null, null, null, null, null, null, null, null, 0, null,
                EnumSet.of(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK, ManaColor.RED, ManaColor.GREEN), true,
                null);
    }

    /** Convenience factory for a kicker paid by foraging. */
    public static KickerEffect forage() {
        return new KickerEffect(null, null, null, null, null, null, null, null, null, 0, null, null, false,
                new ForageCost());
    }

    /**
     * Bargain (CR 702.166a): "As an additional cost to cast this spell, you may sacrifice an artifact, enchantment, or
     * token." Paying it doesn't kick the spell; "if this spell was bargained" is the {@code Kicked} condition.
     */
    public static KickerEffect bargain() {
        return new KickerEffect(null, new PermanentAnyOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentIsEnchantmentPredicate(),
                new PermanentIsTokenPredicate())),
                "an artifact, enchantment, or token", null, null, null, null, null, null, 1, null, null, false, null,
                false);
    }

    /**
     * Whether the optional cost {@code card} itself declares is a kicker cost, so that paying it kicks the spell
     * (CR 702.33d).
     */
    public static boolean kicksWhenPaid(Card card) {
        return card.getStaticEffects().stream()
                .filter(KickerEffect.class::isInstance)
                .map(KickerEffect.class::cast)
                .findFirst().map(KickerEffect::countsAsKicker)
                .orElse(false);
    }

    public boolean hasSacrificeCost() {
        return sacrificePredicate != null;
    }

    /** This kicker without its mana component, for casts that fold that mana into the spell's total cost. */
    public KickerEffect withoutManaCost() {
        return new KickerEffect(null, sacrificePredicate, sacrificeDescription, tapPredicate, tapDescription,
                returnPredicate, returnDescription, discardPredicate, discardDescription, sacrificeCount,
                lifeCost, xColorRestrictions, xUsesEachColorAtMostOnce, forageCost, countsAsKicker, assist);
    }

    /** This kicker as its caster pays it once another player pays {@code mana} of its generic mana (CR 702.132a). */
    public KickerEffect assistedWith(int mana) {
        String left = new ManaCost(cost).reducedBy(new ManaCost("{" + mana + "}")).toManaCostString();
        return new KickerEffect(left.isEmpty() ? "{0}" : left, sacrificePredicate, sacrificeDescription,
                tapPredicate, tapDescription, returnPredicate, returnDescription, discardPredicate,
                discardDescription, sacrificeCount, lifeCost, xColorRestrictions, xUsesEachColorAtMostOnce,
                forageCost, countsAsKicker, assist);
    }

    public boolean hasManaCost() {
        return cost != null && !cost.isEmpty();
    }

    public boolean hasTapCost() {
        return tapPredicate != null;
    }

    public boolean hasReturnCost() {
        return returnPredicate != null;
    }

    public boolean hasDiscardCost() {
        return discardPredicate != null;
    }

    public boolean hasLifeCost() {
        return lifeCost != null;
    }

    public boolean hasForageCost() {
        return forageCost != null;
    }

    public boolean hasXColorRestriction() {
        return !xColorRestrictions.isEmpty();
    }
}
