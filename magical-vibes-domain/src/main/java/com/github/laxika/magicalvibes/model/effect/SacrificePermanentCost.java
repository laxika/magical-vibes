package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Additional/activation/resolution cost: sacrifice {@code count} permanents matching {@code filter}, chosen by the
 * payer and sacrificed together. One permanent ("Sacrifice an artifact") is the constructors; several ("Sacrifice
 * three artifacts", "sacrifice two lands") are {@link #of(int, PermanentPredicate)}. "Sacrifice a creature" is
 * {@link #creature()} and "Sacrifice another creature" {@link #anotherCreature()}; the {@code tracking…} and
 * {@link #snapshottingPermanent()} withers add what the ability remembers about the sacrificed permanent. A spell's single
 * sacrifice is chosen through the cast's sacrifice id, a spell's multiple sacrifice through its sacrifice id list.
 *
 * @param filter                   the permanents that may be sacrificed
 * @param description              the noun prompts and log lines use: with one permanent, its singular form with or
 *                                 without an article ("an artifact", "Food"); with several, the plural noun
 *                                 ("nonland permanents", "Mountains"); {@code null} for "permanent(s)"
 * @param excludeSource            when true, the ability's own source cannot be sacrificed ("another")
 * @param trackSacrificedPower     when true, the sacrificed permanent's effective power is
 *                                 snapshotted into the ability's xValue at payment, so a
 *                                 companion effect can scale off it via {@code XValue}
 *                                 (Freyalise Supplicant)
 * @param trackSacrificedManaValue when true, the sacrificed permanent's mana value is
 *                                 snapshotted into the ability's xValue at payment
 *                                 (Soldevi Adnate)
 * @param trackSacrificedToughness when true, the sacrificed permanent's effective toughness is
 *                                 snapshotted into the ability's xValue at payment
 *                                 (Korozda Guildmage)
 * @param optional                 when true, a spell may pay this cost by sacrificing zero or one
 *                                 matching permanent
 * @param count                    how many permanents are sacrificed (at least 1); the tracking, snapshot and optional
 *                                 components are for a single sacrifice only
 * @param trackSacrificedColorSymbols when non-null, the number of mana symbols of this color in the sacrificed
 *                                 permanent's mana cost is snapshotted into the activated ability's xValue at payment
 *                                 (Fiery Bombardment)
 */
public record SacrificePermanentCost(PermanentPredicate filter, String description, boolean excludeSource,
                                     boolean trackSacrificedPower,
                                     boolean trackSacrificedManaValue,
                                     boolean trackSacrificedToughness,
                                     boolean recordSacrificedPermanentSnapshot,
                                     boolean optional,
                                     int count,
                                     ManaColor trackSacrificedColorSymbols) implements CostEffect {

    private static final PermanentPredicate CREATURE = new PermanentIsCreaturePredicate();

    public SacrificePermanentCost {
        if (count < 1) {
            throw new IllegalArgumentException("A sacrifice cost sacrifices at least one permanent: " + count);
        }
        if (count > 1 && (excludeSource || trackSacrificedPower || trackSacrificedManaValue || trackSacrificedToughness
                || recordSacrificedPermanentSnapshot || optional || trackSacrificedColorSymbols != null)) {
            throw new IllegalArgumentException(
                    "Excluding the source, tracking, snapshots and optional payment are for a single sacrifice");
        }
    }

    public SacrificePermanentCost(PermanentPredicate filter, String description, boolean excludeSource,
                                  boolean trackSacrificedPower, boolean trackSacrificedManaValue,
                                  boolean trackSacrificedToughness, boolean recordSacrificedPermanentSnapshot,
                                  boolean optional, int count) {
        this(filter, description, excludeSource, trackSacrificedPower, trackSacrificedManaValue,
                trackSacrificedToughness, recordSacrificedPermanentSnapshot, optional, count, null);
    }

    public SacrificePermanentCost(PermanentPredicate filter, String description) {
        this(filter, description, true, false, false, false, false, false, 1);
    }

    public SacrificePermanentCost(PermanentPredicate filter, String description, boolean excludeSource) {
        this(filter, description, excludeSource, false, false, false, false, false, 1);
    }

    public SacrificePermanentCost(PermanentPredicate filter, String description, boolean excludeSource,
                                  boolean trackSacrificedPower) {
        this(filter, description, excludeSource, trackSacrificedPower, false, false, false, false, 1);
    }

    public SacrificePermanentCost(PermanentPredicate filter, String description, boolean excludeSource,
                                  boolean trackSacrificedPower, boolean trackSacrificedManaValue,
                                  boolean trackSacrificedToughness) {
        this(filter, description, excludeSource, trackSacrificedPower, trackSacrificedManaValue,
                trackSacrificedToughness, false, false, 1);
    }

    public SacrificePermanentCost(PermanentPredicate filter, String description, boolean excludeSource,
                                  boolean trackSacrificedPower, boolean trackSacrificedManaValue,
                                  boolean trackSacrificedToughness,
                                  boolean recordSacrificedPermanentSnapshot) {
        this(filter, description, excludeSource, trackSacrificedPower, trackSacrificedManaValue,
                trackSacrificedToughness, recordSacrificedPermanentSnapshot, false, 1);
    }

    /**
     * "Sacrifice {@code count} [permanents]": that many permanents matching {@code filter}, the source among them when
     * it matches ("Sacrifice three artifacts"); prompts name them "permanents".
     */
    public static SacrificePermanentCost of(int count, PermanentPredicate filter) {
        return of(count, filter, null);
    }

    /**
     * "Sacrifice {@code count} {@code description}" ("two lands", "three Forests"), the source among them when it
     * matches; {@code description} is the plural noun, or the singular one when {@code count} is 1.
     */
    public static SacrificePermanentCost of(int count, PermanentPredicate filter, String description) {
        return new SacrificePermanentCost(filter, description, false, false, false, false, false, false, count);
    }

    /** "Sacrifice a creature": any creature its payer controls, the source included. */
    public static SacrificePermanentCost creature() {
        return new SacrificePermanentCost(CREATURE, "a creature", false);
    }

    /** "Sacrifice another creature": any creature its payer controls other than the ability's source. */
    public static SacrificePermanentCost anotherCreature() {
        return new SacrificePermanentCost(CREATURE, "another creature", true);
    }

    /** This cost, snapshotting the sacrificed permanent's effective power into the ability's xValue. */
    public SacrificePermanentCost trackingPower() {
        return new SacrificePermanentCost(filter, description, excludeSource, true, trackSacrificedManaValue,
                trackSacrificedToughness, recordSacrificedPermanentSnapshot, optional, count,
                trackSacrificedColorSymbols);
    }

    /** This cost, snapshotting the sacrificed permanent's mana value into the ability's xValue. */
    public SacrificePermanentCost trackingManaValue() {
        return new SacrificePermanentCost(filter, description, excludeSource, trackSacrificedPower, true,
                trackSacrificedToughness, recordSacrificedPermanentSnapshot, optional, count,
                trackSacrificedColorSymbols);
    }

    /** This cost, snapshotting the sacrificed permanent's effective toughness into the ability's xValue. */
    public SacrificePermanentCost trackingToughness() {
        return new SacrificePermanentCost(filter, description, excludeSource, trackSacrificedPower,
                trackSacrificedManaValue, true, recordSacrificedPermanentSnapshot, optional, count,
                trackSacrificedColorSymbols);
    }

    /**
     * This cost, snapshotting the number of {@code color} mana symbols in the sacrificed permanent's mana cost into the
     * activated ability's xValue.
     */
    public SacrificePermanentCost trackingColorSymbols(ManaColor color) {
        return new SacrificePermanentCost(filter, description, excludeSource, trackSacrificedPower,
                trackSacrificedManaValue, trackSacrificedToughness, recordSacrificedPermanentSnapshot, optional, count,
                color);
    }

    /** This cost, preserving the sacrificed permanent's battlefield characteristics for a later effect. */
    public SacrificePermanentCost snapshottingPermanent() {
        return new SacrificePermanentCost(filter, description, excludeSource, trackSacrificedPower,
                trackSacrificedManaValue, trackSacrificedToughness, true, optional, count,
                trackSacrificedColorSymbols);
    }

    /** Preserves the sacrificed permanent's battlefield characteristics for a later effect. */
    public static SacrificePermanentCost withPermanentSnapshot(PermanentPredicate filter,
                                                                String description) {
        return new SacrificePermanentCost(filter, description, true, false, false, false, true, false, 1);
    }

    /** Creates an optional spell cost that sacrifices zero or one matching permanent. */
    public static SacrificePermanentCost optional(PermanentPredicate filter, String description) {
        return new SacrificePermanentCost(filter, description, false, false, false, false, false, true, 1);
    }

    public boolean recordsSacrificedPermanentSnapshot() {
        return recordSacrificedPermanentSnapshot;
    }

    /** True when this sacrifices several permanents, chosen and paid as a group. */
    public boolean multiple() {
        return count > 1;
    }

    /** True when the sacrifice records nothing about what was sacrificed and is not optional. */
    public boolean plain() {
        return !trackSacrificedPower && !trackSacrificedManaValue && !trackSacrificedToughness
                && !recordSacrificedPermanentSnapshot && !optional && trackSacrificedColorSymbols == null;
    }

    /** True when this cost snapshots something about the sacrificed permanent into the ability's xValue. */
    public boolean tracksSacrificedValue() {
        return trackSacrificedPower || trackSacrificedManaValue || trackSacrificedToughness
                || trackSacrificedColorSymbols != null;
    }

    @Override
    public PermanentPredicate consumedPermanentFilter() {
        return filter;
    }

    @Override
    public boolean sacrificesChosenPermanent() {
        return true;
    }

    /** True for a single sacrifice of any creature ("Sacrifice a creature" / "another creature"). */
    @Override
    public boolean sacrificesChosenCreature() {
        return !multiple() && CREATURE.equals(filter);
    }

    /** A single sacrificed permanent is kept as a card snapshot on the activated ability's stack entry. */
    @Override
    public boolean tracksSacrificedCard() {
        return !multiple();
    }
}
