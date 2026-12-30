package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CountWords;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Additional/activation/resolution cost: sacrifice {@code count} permanents matching {@code filter}, chosen by the
 * payer and sacrificed together. One permanent ("Sacrifice an artifact") is the constructors; several ("Sacrifice
 * three artifacts", "sacrifice two lands") are {@link #of(int, PermanentPredicate)}. "Sacrifice a creature" is
 * {@link #creature()} and "Sacrifice another creature" {@link #anotherCreature()}; the {@code tracking…} and
 * {@link #snapshottingPermanent()} withers add what the ability remembers about the sacrificed permanent. A spell's single
 * sacrifice is chosen through the cast's sacrifice id, a spell's multiple sacrifice through its sacrifice id list, and
 * one a casting option lists through that cost's {@code CostPayment}.
 *
 * <p>The count forms ({@link Form}) sacrifice a number of permanents that isn't fixed by the card: any number or up to
 * N ({@link #anyNumber}, {@link #upTo}), an announced X ({@link #x}), all matching ones ({@link #all}) or half of them,
 * rounded up ({@link #halfRoundedUp}). Each is chosen and paid as a group ({@link #multiple()}) on its own payment path,
 * so a consumer of a fixed count asks {@link #exactCount()} first and refuses a form it does not pay.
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
 * @param form                     how many permanents are sacrificed: {@code count} of them, or one of the count forms
 *                                 (see {@link Form})
 * @param trackDistinctCardTypes   with {@link Form#ANY_NUMBER} on an activated ability, whether the number of distinct
 *                                 card types among the sacrificed permanents becomes the ability's X (Baba Lysaga)
 * @param requireAtLeastOne        with {@link Form#X}, whether the announced X must be at least one ("X can't be 0",
 *                                 "one or more artifacts")
 */
public record SacrificePermanentCost(PermanentPredicate filter, @RulesTextLabel String description, boolean excludeSource,
                                     boolean trackSacrificedPower,
                                     boolean trackSacrificedManaValue,
                                     boolean trackSacrificedToughness,
                                     boolean recordSacrificedPermanentSnapshot,
                                     boolean optional,
                                     int count,
                                     ManaColor trackSacrificedColorSymbols,
                                     Form form,
                                     boolean trackDistinctCardTypes,
                                     boolean requireAtLeastOne) implements CostEffect {

    private static final PermanentPredicate CREATURE = new PermanentIsCreaturePredicate();

    /** How many matching permanents the cost sacrifices. */
    public enum Form {
        /** Exactly {@code count} permanents, chosen by the payer. */
        EXACTLY,
        /**
         * Any number of permanents up to {@code count} ({@link Integer#MAX_VALUE} for "any number"), zero included,
         * chosen by the payer; the number sacrificed (or, tracked, their total power or distinct card types) becomes X.
         */
        ANY_NUMBER,
        /**
         * X permanents, X announced as the spell is cast or the ability is activated (CR 107.3a, 601.2b, 602.2b) and
         * bounded by the matching permanents; as a spell's cost, one its casting option lists.
         */
        X,
        /**
         * Every matching permanent the payer controls, with no choice; zero is a legal payment, and a matching permanent
         * that can't be sacrificed makes the cost unpayable (CR 118.3).
         */
        ALL,
        /** Half the matching permanents the payer controls, rounded up, chosen by the payer; a spell's cost only. */
        HALF_ROUNDED_UP
    }

    public SacrificePermanentCost {
        if (form == null) {
            throw new IllegalArgumentException("A sacrifice cost needs a form");
        }
        if (count < 1) {
            throw new IllegalArgumentException("A sacrifice cost sacrifices at least one permanent: " + count);
        }
        if (count > 1 && form == Form.EXACTLY && (excludeSource || trackSacrificedPower || trackSacrificedManaValue
                || trackSacrificedToughness || recordSacrificedPermanentSnapshot || optional
                || trackSacrificedColorSymbols != null)) {
            throw new IllegalArgumentException(
                    "Excluding the source, tracking, snapshots and optional payment are for a single sacrifice");
        }
        if (form != Form.EXACTLY && (trackSacrificedManaValue || trackSacrificedToughness
                || recordSacrificedPermanentSnapshot || optional || trackSacrificedColorSymbols != null)) {
            throw new IllegalArgumentException("A count form tracks no single sacrificed permanent and isn't optional");
        }
        if (form != Form.ANY_NUMBER && form != Form.EXACTLY && excludeSource) {
            throw new IllegalArgumentException("Only an exact or any-number sacrifice excludes the source");
        }
        if (form != Form.ANY_NUMBER && form != Form.ALL && form != Form.EXACTLY && trackSacrificedPower) {
            throw new IllegalArgumentException("Only an exact, any-number or all sacrifice tracks power");
        }
        if (form != Form.ANY_NUMBER && trackDistinctCardTypes) {
            throw new IllegalArgumentException("Only an any-number sacrifice tracks distinct card types");
        }
        if (form != Form.X && requireAtLeastOne) {
            throw new IllegalArgumentException("Only an X sacrifice requires X to be at least one");
        }
        if ((form == Form.X || form == Form.ALL || form == Form.HALF_ROUNDED_UP) && count != 1) {
            throw new IllegalArgumentException("An X, all or half sacrifice has no count");
        }
    }

    public SacrificePermanentCost(PermanentPredicate filter, String description, boolean excludeSource,
                                  boolean trackSacrificedPower, boolean trackSacrificedManaValue,
                                  boolean trackSacrificedToughness, boolean recordSacrificedPermanentSnapshot,
                                  boolean optional, int count, ManaColor trackSacrificedColorSymbols) {
        this(filter, description, excludeSource, trackSacrificedPower, trackSacrificedManaValue,
                trackSacrificedToughness, recordSacrificedPermanentSnapshot, optional, count,
                trackSacrificedColorSymbols, Form.EXACTLY, false, false);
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

    /**
     * "Sacrifice any number of [permanents matching {@code filter}]", zero included, the source among them when it
     * matches; the number sacrificed becomes X (Devouring Greed's Spirits).
     */
    public static SacrificePermanentCost anyNumber(PermanentPredicate filter) {
        return upTo(Integer.MAX_VALUE, filter);
    }

    /** "Sacrifice up to {@code maximum} [permanents matching {@code filter}]" (Baba Lysaga's three permanents). */
    public static SacrificePermanentCost upTo(int maximum, PermanentPredicate filter) {
        return form(Form.ANY_NUMBER, maximum, filter, false);
    }

    /**
     * "Sacrifice X [permanents matching {@code filter}]", X announced as the ability is activated (Springjack Pasture)
     * or the spell is cast (Firecat Blitz).
     */
    public static SacrificePermanentCost x(PermanentPredicate filter) {
        return form(Form.X, 1, filter, false);
    }

    /** "Sacrifice X [permanents matching {@code filter}]. X can't be 0" / "Sacrifice one or more artifacts". */
    public static SacrificePermanentCost xAtLeastOne(PermanentPredicate filter) {
        return form(Form.X, 1, filter, true);
    }

    /** "Sacrifice all [permanents matching {@code filter}] you control" (Tomb of Urami's lands). */
    public static SacrificePermanentCost all(PermanentPredicate filter) {
        return form(Form.ALL, 1, filter, false);
    }

    /** "Sacrifice half the [permanents matching {@code filter}] you control, rounded up" (Tectonic Split's lands). */
    public static SacrificePermanentCost halfRoundedUp(PermanentPredicate filter) {
        return form(Form.HALF_ROUNDED_UP, 1, filter, false);
    }

    private static SacrificePermanentCost form(Form form, int count, PermanentPredicate filter,
                                               boolean requireAtLeastOne) {
        return new SacrificePermanentCost(filter, null, false, false, false, false, false, false, count, null, form,
                false, requireAtLeastOne);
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
                trackSacrificedColorSymbols, form, trackDistinctCardTypes, requireAtLeastOne);
    }

    /**
     * This any-number cost, the number of distinct card types among the sacrificed permanents becoming the activated
     * ability's X instead of their number (Baba Lysaga).
     */
    public SacrificePermanentCost trackingDistinctCardTypes() {
        return new SacrificePermanentCost(filter, description, excludeSource, trackSacrificedPower,
                trackSacrificedManaValue, trackSacrificedToughness, recordSacrificedPermanentSnapshot, optional, count,
                trackSacrificedColorSymbols, form, true, requireAtLeastOne);
    }

    /** This any-number cost, the ability's own source not among the permanents that may be sacrificed. */
    public SacrificePermanentCost excludingSource() {
        return new SacrificePermanentCost(filter, description, true, trackSacrificedPower,
                trackSacrificedManaValue, trackSacrificedToughness, recordSacrificedPermanentSnapshot, optional, count,
                trackSacrificedColorSymbols, form, trackDistinctCardTypes, requireAtLeastOne);
    }

    /** This cost, snapshotting the sacrificed permanent's mana value into the ability's xValue. */
    public SacrificePermanentCost trackingManaValue() {
        return new SacrificePermanentCost(filter, description, excludeSource, trackSacrificedPower, true,
                trackSacrificedToughness, recordSacrificedPermanentSnapshot, optional, count,
                trackSacrificedColorSymbols, form, trackDistinctCardTypes, requireAtLeastOne);
    }

    /** This cost, snapshotting the sacrificed permanent's effective toughness into the ability's xValue. */
    public SacrificePermanentCost trackingToughness() {
        return new SacrificePermanentCost(filter, description, excludeSource, trackSacrificedPower,
                trackSacrificedManaValue, true, recordSacrificedPermanentSnapshot, optional, count,
                trackSacrificedColorSymbols, form, trackDistinctCardTypes, requireAtLeastOne);
    }

    /**
     * This cost, snapshotting the number of {@code color} mana symbols in the sacrificed permanent's mana cost into the
     * activated ability's xValue.
     */
    public SacrificePermanentCost trackingColorSymbols(ManaColor color) {
        return new SacrificePermanentCost(filter, description, excludeSource, trackSacrificedPower,
                trackSacrificedManaValue, trackSacrificedToughness, recordSacrificedPermanentSnapshot, optional, count,
                color, form, trackDistinctCardTypes, requireAtLeastOne);
    }

    /** This cost, preserving the sacrificed permanent's battlefield characteristics for a later effect. */
    public SacrificePermanentCost snapshottingPermanent() {
        return new SacrificePermanentCost(filter, description, excludeSource, trackSacrificedPower,
                trackSacrificedManaValue, trackSacrificedToughness, true, optional, count,
                trackSacrificedColorSymbols, form, trackDistinctCardTypes, requireAtLeastOne);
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

    /** True when this sacrifices several permanents (a count above one or a count form), chosen and paid as a group. */
    public boolean multiple() {
        return count > 1 || form != Form.EXACTLY;
    }

    /** What an exact count of permanents sacrifices, as a sentence names it: "a land", "two lands", "a permanent". */
    public String exactPhrase() {
        return phrase(count);
    }

    /** {@code number} of the permanents this sacrifices, as a sentence names them. */
    public String phrase(int number) {
        if (number == 1) {
            return description == null ? "a permanent" : CountWords.withArticle(description);
        }
        return CountWords.of(number) + " " + (description == null ? "permanents" : description);
    }

    /** True when the sacrifice records nothing about what was sacrificed and is not optional. */
    public boolean plain() {
        return !trackSacrificedPower && !trackSacrificedManaValue && !trackSacrificedToughness
                && !recordSacrificedPermanentSnapshot && !optional && trackSacrificedColorSymbols == null
                && !trackDistinctCardTypes;
    }

    /** True when this sacrifices exactly {@code count} permanents rather than a count form. */
    public boolean exactCount() {
        return form == Form.EXACTLY;
    }

    /** True for the any-number (or up-to) form. */
    public boolean anyNumberForm() {
        return form == Form.ANY_NUMBER;
    }

    /** True for the announced-X form. */
    public boolean xForm() {
        return form == Form.X;
    }

    /** True for the all-matching form. */
    public boolean allForm() {
        return form == Form.ALL;
    }

    /** True for the half-rounded-up form. */
    public boolean halfForm() {
        return form == Form.HALF_ROUNDED_UP;
    }

    /** The number of permanents the half form sacrifices from {@code matching} matching ones. */
    public int halfOf(int matching) {
        return (matching + 1) / 2;
    }

    /**
     * True when this single sacrifice snapshots something about the sacrificed permanent into the ability's xValue (an
     * any-number or all sacrifice's total power is read on its own payment path).
     */
    public boolean tracksSacrificedValue() {
        return exactCount() && (trackSacrificedPower || trackSacrificedManaValue || trackSacrificedToughness
                || trackSacrificedColorSymbols != null);
    }

    /**
     * The permanents the payer chooses among: an exact, any-number or half sacrifice's filter; none for the X form
     * (paid through its own activation choice or a casting option's payment, never a spell's sacrifice id) or the all
     * form (no choice).
     */
    @Override
    public PermanentPredicate consumedPermanentFilter() {
        return form == Form.X || form == Form.ALL ? null : filter;
    }

    /**
     * True when the payer picks permanents through a permanent choice: an exact, X or half sacrifice (an any-number one
     * is a multi-permanent choice, an all one no choice).
     */
    @Override
    public boolean sacrificesChosenPermanent() {
        return form != Form.ANY_NUMBER && form != Form.ALL;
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

    @Override
    public PaidWith paidWith() {
        if (allForm()) {
            return PaidWith.NOTHING;
        }
        return PaidWith.permanents(CostAction.SACRIFICE,
                "Sacrifice " + (exactCount() ? exactPhrase() : description == null ? "permanents" : description),
                exactCount() ? count : PaidWith.OPEN, multiple() ? Takes.ANY : Takes.ONE).includingX(xForm());
    }
}
