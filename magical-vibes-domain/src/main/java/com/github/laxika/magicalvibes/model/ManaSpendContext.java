package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * What a mana payment is for, built once per payment by the engine and handed to {@link ManaCost}'s
 * {@code canPay}/{@code pay}. It says which restricted mana the payment may spend and how mana may be spent
 * on it; {@link ManaCost} needs no engine services to read it.
 *
 * @param purpose                             what kind of payment this is
 * @param source                              the spell's card or the ability's source card, or {@code null}
 *                                            when the payment has none
 * @param buckets                             the restricted-mana buckets of the pool this payment may spend
 * @param acceptedRestrictions                the restrictions of restricted mana units this payment may spend,
 *                                            because what is paid for meets them (CR 106.6)
 * @param subtypeSpellOrAbility               subtypes for "spells or abilities of that type" mana
 * @param subtypeSpellOnly                    subtypes for "spells of that type" mana
 * @param subtypeCreatureSourceSpellOrAbility subtypes for "creature spells or abilities of creature
 *                                            sources of that type" mana
 * @param subtypeOrPlaneswalkerSpell          which "subtype or planeswalker spell" mana kinds apply
 * @param spending                            a permission to spend mana as though it were mana of any
 *                                            color or type for this payment (CR 609.4b)
 * @param cost                                the shape of the cost being paid, which mana restricted to costs
 *                                            of a shape is judged by
 */
public record ManaSpendContext(Purpose purpose,
                               Card source,
                               Set<Bucket> buckets,
                               Set<ManaRestriction> acceptedRestrictions,
                               Set<CardSubtype> subtypeSpellOrAbility,
                               Set<CardSubtype> subtypeSpellOnly,
                               Set<CardSubtype> subtypeCreatureSourceSpellOrAbility,
                               Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpell,
                               AnyManaSpending spending,
                               CostShape cost) {

    /** A payment with no restricted mana and no spending permission beyond the pool's own. */
    public static final ManaSpendContext NONE = new ManaSpendContext(Purpose.OTHER, null, Set.of(),
            Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), AnyManaSpending.NONE, CostShape.NONE);

    /** What kind of payment is being made. */
    public enum Purpose {
        /** Casting a spell. */
        SPELL,
        /** Activating an ability. */
        ABILITY,
        /** Taking a special action (CR 116.2), such as unlocking a Room or foretelling a card. */
        SPECIAL_ACTION,
        /** A cost paid while a spell or ability resolves, such as Mana Leak's or an echo cost. */
        RESOLUTION_COST,
        /** Any other payment. */
        OTHER
    }

    /**
     * A restricted-mana bucket of the {@link ManaPool} whose mana a payment may spend because what is
     * being paid for meets the mana's restriction.
     */
    public enum Bucket {
        /** Artifact-only mana: artifact spells and artifact abilities (Vedalken Engineer, Guidelight Optimizer). */
        ARTIFACT,
        /** Mana for abilities of artifacts only (Soldevi Machinist); excludes artifact-spell-only mana. */
        ARTIFACT_ABILITY,
        /** Mana for Myr spells and abilities only. */
        MYR,
        /** Powerstone mana, which can't be spent on nonartifact spells. */
        POWERSTONE,
        /** Red mana for creature or artifact spells only (Geosurge). */
        RESTRICTED_RED,
        /** Mana for instant and sorcery spells only. */
        INSTANT_SORCERY,
        /** Mana for creature spells only; with mana value four or more or {X}, also that bucket. */
        CREATURE_SPELL,
        /** Mana for spells with mana value four or greater only. */
        MANA_VALUE_AT_LEAST_FOUR,
        /** Mana for colorless spells, abilities of colorless permanents, or costs containing {C}. */
        COLORLESS_SPELL_OR_PERMANENT_ABILITY,
        /** Mana for spells cast with flashback only. */
        FLASHBACK
    }

    /**
     * The shape of the cost a payment pays, for mana restricted to costs of a shape.
     *
     * @param hasX             whether the cost contains {X}, chosen as 0 or not
     * @param cumulativeUpkeep whether it is a cumulative upkeep cost (CR 702.24a)
     */
    public record CostShape(boolean hasX, boolean cumulativeUpkeep) {

        /** A cost with no shape mana is restricted to. */
        public static final CostShape NONE = new CostShape(false, false);

        /** Whether this shape or {@code other} has each fact. */
        public CostShape or(CostShape other) {
            return new CostShape(hasX || other.hasX, cumulativeUpkeep || other.cumulativeUpkeep);
        }
    }

    public ManaSpendContext {
        Objects.requireNonNull(purpose, "purpose");
        buckets = buckets.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(buckets));
        acceptedRestrictions = acceptedRestrictions == null || acceptedRestrictions.isEmpty() ? Set.of()
                : Set.copyOf(acceptedRestrictions);
        subtypeSpellOrAbility = copyOf(subtypeSpellOrAbility);
        subtypeSpellOnly = copyOf(subtypeSpellOnly);
        subtypeCreatureSourceSpellOrAbility = copyOf(subtypeCreatureSourceSpellOrAbility);
        subtypeOrPlaneswalkerSpell = subtypeOrPlaneswalkerSpell == null ? Set.of()
                : Set.copyOf(subtypeOrPlaneswalkerSpell);
        spending = spending == null ? AnyManaSpending.NONE : spending;
        cost = cost == null ? CostShape.NONE : cost;
    }

    private static Set<CardSubtype> copyOf(Set<CardSubtype> subtypes) {
        return subtypes == null || subtypes.isEmpty() ? Set.of() : Set.copyOf(subtypes);
    }

    /** A spell payment for {@code card}. */
    public static ManaSpendContext spell(Card card) {
        return NONE.withPurpose(Purpose.SPELL, card);
    }

    /** An ability payment for an ability of {@code source}. */
    public static ManaSpendContext ability(Card source) {
        return NONE.withPurpose(Purpose.ABILITY, source);
    }

    /** A payment of the given kind with no source card. */
    public static ManaSpendContext of(Purpose purpose) {
        return NONE.withPurpose(purpose, null);
    }

    /** This context for a payment of {@code newPurpose} for {@code newSource}. */
    public ManaSpendContext withPurpose(Purpose newPurpose, Card newSource) {
        return new ManaSpendContext(newPurpose, newSource, buckets, acceptedRestrictions, subtypeSpellOrAbility,
                subtypeSpellOnly, subtypeCreatureSourceSpellOrAbility, subtypeOrPlaneswalkerSpell, spending, cost);
    }

    /** Whether this payment may spend the mana of {@code bucket}. */
    public boolean accepts(Bucket bucket) {
        return buckets.contains(bucket);
    }

    /** This context also accepting {@code bucket} when {@code condition} holds. */
    public ManaSpendContext acceptingIf(boolean condition, Bucket bucket) {
        if (!condition || accepts(bucket)) {
            return this;
        }
        EnumSet<Bucket> more = EnumSet.of(bucket);
        more.addAll(buckets);
        return new ManaSpendContext(purpose, source, more, acceptedRestrictions, subtypeSpellOrAbility,
                subtypeSpellOnly, subtypeCreatureSourceSpellOrAbility, subtypeOrPlaneswalkerSpell, spending, cost);
    }

    /** This context also accepting every one of {@code more}. */
    public ManaSpendContext accepting(Bucket... more) {
        ManaSpendContext context = this;
        for (Bucket bucket : more) {
            context = context.acceptingIf(true, bucket);
        }
        return context;
    }

    /** Whether this payment may spend mana units carrying {@code restriction}. */
    public boolean accepts(ManaRestriction restriction) {
        return acceptedRestrictions.contains(restriction);
    }

    /** This context also accepting mana units carrying any of {@code restrictions}. */
    public ManaSpendContext acceptingRestrictions(Set<? extends ManaRestriction> restrictions) {
        if (acceptedRestrictions.containsAll(restrictions)) {
            return this;
        }
        Set<ManaRestriction> more = new HashSet<>(acceptedRestrictions);
        more.addAll(restrictions);
        return new ManaSpendContext(purpose, source, buckets, more, subtypeSpellOrAbility,
                subtypeSpellOnly, subtypeCreatureSourceSpellOrAbility, subtypeOrPlaneswalkerSpell, spending, cost);
    }

    /** This context with the subtypes of the subtype-restricted mana kinds this payment may spend. */
    public ManaSpendContext withSubtypes(Set<CardSubtype> spellOrAbility, Set<CardSubtype> spellOnly,
                                         Set<CardSubtype> creatureSourceSpellOrAbility,
                                         Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> orPlaneswalkerSpell) {
        return new ManaSpendContext(purpose, source, buckets, acceptedRestrictions, spellOrAbility, spellOnly,
                creatureSourceSpellOrAbility, orPlaneswalkerSpell, spending, cost);
    }

    /** This context paying a cost of {@code newCost}'s shape as well as its own. */
    public ManaSpendContext withCost(CostShape newCost) {
        CostShape combined = cost.or(newCost);
        return combined.equals(cost) ? this : new ManaSpendContext(purpose, source, buckets, acceptedRestrictions,
                subtypeSpellOrAbility, subtypeSpellOnly, subtypeCreatureSourceSpellOrAbility,
                subtypeOrPlaneswalkerSpell, spending, combined);
    }

    /** This context with mana spendable as {@code newSpending} allows. */
    public ManaSpendContext withSpending(AnyManaSpending newSpending) {
        return new ManaSpendContext(purpose, source, buckets, acceptedRestrictions, subtypeSpellOrAbility,
                subtypeSpellOnly, subtypeCreatureSourceSpellOrAbility, subtypeOrPlaneswalkerSpell, newSpending, cost);
    }
}
