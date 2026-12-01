package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Additional/activation/resolution cost: sacrifice {@code count} permanents matching {@code filter}, chosen by the
 * payer and sacrificed together. One permanent ("Sacrifice an artifact") is the constructors; several ("Sacrifice
 * three artifacts", "sacrifice two lands") are {@link #of(int, PermanentPredicate)}. A spell's single sacrifice is
 * chosen through the cast's sacrifice id, a spell's multiple sacrifice through its sacrifice id list.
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
 */
public record SacrificePermanentCost(PermanentPredicate filter, String description, boolean excludeSource,
                                     boolean trackSacrificedPower,
                                     boolean trackSacrificedManaValue,
                                     boolean trackSacrificedToughness,
                                     boolean recordSacrificedPermanentSnapshot,
                                     boolean optional,
                                     int count) implements CostEffect {

    public SacrificePermanentCost {
        if (count < 1) {
            throw new IllegalArgumentException("A sacrifice cost sacrifices at least one permanent: " + count);
        }
        if (count > 1 && (excludeSource || trackSacrificedPower || trackSacrificedManaValue || trackSacrificedToughness
                || recordSacrificedPermanentSnapshot || optional)) {
            throw new IllegalArgumentException(
                    "Excluding the source, tracking, snapshots and optional payment are for a single sacrifice");
        }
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
                && !recordSacrificedPermanentSnapshot && !optional;
    }

    @Override
    public PermanentPredicate consumedPermanentFilter() {
        return filter;
    }

    @Override
    public boolean sacrificesChosenPermanent() {
        return true;
    }
}
