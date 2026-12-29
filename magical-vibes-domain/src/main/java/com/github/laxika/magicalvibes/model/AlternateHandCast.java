package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.condition.DuringYourDeclareBlockers;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;

import java.util.List;
import java.util.Set;

/**
 * An alternate casting cost from hand that replaces the normal mana cost
 * (e.g. Demon of Death's Gate: pay 6 life and sacrifice 3 black creatures).
 *
 * <p>When {@code prowlDamageSubtypes} is non-empty this option models the prowl keyword: the
 * alternate cost may only be used if the caster dealt combat damage to a player this turn with a
 * source that had any of the spell's creature types (CR 702.76a). The set is the types printed on the card
 * (Rogue for Knowledge Exploitation, Faerie and Rogue for Latchkey Faerie); the engine reads the spell's current
 * creature types, which type-changing effects can change ({@code CastingCostService.prowlConditionMet}).
 *
 * <p>{@code availabilityCondition}, when non-null, gates the alternate cost on an arbitrary
 * game-state condition (e.g. Qasali Ambusher's "if a creature is attacking you and you control a
 * Forest and a Plains"). {@code grantsFlash} additionally lets the alternate cast be made any time
 * the caster has priority ("as though it had flash"). No mana and no costs model a free
 * cast ("without paying its mana cost").
 *
 * <p>{@code reduceManaBySacrificedManaValue} models emerge (CR 702.119a): the alternate cost's mana
 * component is reduced by generic mana equal to the sacrificed creature's mana value (colored
 * components cannot be reduced). Pair the mana with a {@link SacrificePermanentCost}.
 */
public record AlternateHandCast(ManaCastingCost mana, List<CostEffect> costs, Set<CardSubtype> prowlDamageSubtypes,
                                Condition availabilityCondition, boolean grantsFlash,
                                boolean reduceManaBySacrificedManaValue,
                                boolean reduceManaBySacrificedManaCost,
                                boolean spectacle, boolean sneak, TargetFilter alternateTargetFilter,
                                boolean castTransformed, boolean blitz,
                                boolean mutate) implements CastingOption {

    public AlternateHandCast(ManaCastingCost mana, List<CostEffect> costs, Set<CardSubtype> prowlDamageSubtypes,
                             Condition availabilityCondition, boolean grantsFlash,
                             boolean reduceManaBySacrificedManaValue, boolean reduceManaBySacrificedManaCost,
                             boolean spectacle, boolean sneak, TargetFilter alternateTargetFilter,
                             boolean castTransformed, boolean blitz) {
        this(mana, costs, prowlDamageSubtypes, availabilityCondition, grantsFlash,
                reduceManaBySacrificedManaValue, reduceManaBySacrificedManaCost, spectacle, sneak, alternateTargetFilter,
                castTransformed, blitz, false);
    }

    /** The alternative cost {@code manaCost}. */
    public AlternateHandCast(String manaCost) {
        this(manaCost, List.of());
    }

    /** The alternative cost {@code mana}. */
    public AlternateHandCast(ManaCastingCost mana) {
        this(mana, List.of());
    }

    /** The alternative cost {@code manaCost} and {@code costs}. */
    public AlternateHandCast(String manaCost, List<CostEffect> costs) {
        this(new ManaCastingCost(manaCost), costs);
    }

    private AlternateHandCast(ManaCastingCost mana, List<CostEffect> costs) {
        this(mana, costs, Set.of(), null, false, false, false, false, false, null, false, false);
    }

    /** An alternative cost of {@code costs} without mana; none is a free cast. */
    public AlternateHandCast(List<CostEffect> costs) {
        this((ManaCastingCost) null, costs);
    }

    /** Prowl {@code manaCost}. */
    public AlternateHandCast(String manaCost, Set<CardSubtype> prowlDamageSubtypes) {
        this(new ManaCastingCost(manaCost), List.of(), prowlDamageSubtypes, null, false, false, false, false, false, null,
                false, false);
    }

    /** Convenience constructor for prowl with a single qualifying creature subtype. */
    public AlternateHandCast(String manaCost, CardSubtype prowlDamageSubtype) {
        this(manaCost, Set.of(prowlDamageSubtype));
    }

    /** The alternative cost {@code manaCost}, available while {@code availabilityCondition} is met. */
    public AlternateHandCast(String manaCost, Condition availabilityCondition, boolean grantsFlash) {
        this(manaCost, List.of(), availabilityCondition, grantsFlash);
    }

    /** {@link #AlternateHandCast(List, Condition, boolean)} with {@code manaCost} among the costs. */
    public AlternateHandCast(String manaCost, List<CostEffect> costs, Condition availabilityCondition,
                             boolean grantsFlash) {
        this(new ManaCastingCost(manaCost), costs, Set.of(), availabilityCondition, grantsFlash, false, false, false,
                false, null, false, false);
    }

    /**
     * Convenience constructor for a condition-gated alternate cast, optionally granting flash
     * timing (e.g. Qasali Ambusher's free "as though it had flash" cast).
     */
    public AlternateHandCast(List<CostEffect> costs, Condition availabilityCondition, boolean grantsFlash) {
        this(null, costs, Set.of(), availabilityCondition, grantsFlash, false, false, false, false, null, false, false);
    }

    /**
     * Convenience constructor for emerge: mana + sacrifice alternate cost reduced by the
     * sacrificed permanent's mana value.
     */
    public AlternateHandCast(String manaCost, List<CostEffect> costs, boolean reduceManaBySacrificedManaValue) {
        this(new ManaCastingCost(manaCost), costs, Set.of(), null, false, reduceManaBySacrificedManaValue, false,
                false, false, null, false, false);
    }

    /** Convenience factory for offering alternate costs. */
    public static AlternateHandCast offering(String manaCost, List<CostEffect> costs) {
        return new AlternateHandCast(new ManaCastingCost(manaCost), costs, Set.of(), null, true, false, true, false,
                false, null, false, false);
    }

    /** Creates a spectacle alternate cost gated by its spectacle condition. */
    public static AlternateHandCast spectacle(String manaCost, Condition availabilityCondition) {
        return new AlternateHandCast(new ManaCastingCost(manaCost), List.of(), Set.of(),
                availabilityCondition, false, false, false, true, false, null, false, false);
    }

    /** Creates a Sneak alternate cost using the supplied mana cost. */
    public static AlternateHandCast sneak(String manaCost) {
        return new AlternateHandCast(
                new ManaCastingCost(manaCost),
                List.of(ReturnPermanentToHandCost.youControl(
                        new PermanentIsUnblockedAttackingPredicate(), "unblocked creature you control")),
                Set.of(), new DuringYourDeclareBlockers(), false,
                false, false, false, true, null, false, false);
    }

    /** Creates a cleave alternate cast with a broader target filter. */
    public static AlternateHandCast cleave(String manaCost, TargetFilter alternateTargetFilter) {
        return new AlternateHandCast(new ManaCastingCost(manaCost), List.of(), Set.of(), null,
                false, false, false, false, false, alternateTargetFilter, false, false);
    }

    /** More Than Meets the Eye: cast this card converted for its alternate mana cost. */
    public static AlternateHandCast moreThanMeetsTheEye(String manaCost) {
        return new AlternateHandCast(new ManaCastingCost(manaCost), List.of(), Set.of(), null,
                false, false, false, false, false, null, true, false);
    }

    /** Creates Henzie's blitz alternate cost, which equals the card's mana cost. */
    public static AlternateHandCast blitz(String manaCost) {
        return blitz(manaCost, List.of());
    }

    /** Creates a blitz alternate cost paying {@code manaCost} and {@code costs} (e.g. "Pay 2 life"). */
    public static AlternateHandCast blitz(String manaCost, List<CostEffect> costs) {
        return new AlternateHandCast(new ManaCastingCost(manaCost), costs, Set.of(), null,
                false, false, false, false, false, null, false, true);
    }

    /** Mutate for {@code manaCost}, targeting a non-Human creature with the spell's owner (CR 702.140a). */
    public static AlternateHandCast mutate(String manaCost) {
        return mutate(manaCost, new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.HUMAN)))),
                "Mutate requires a non-Human creature with the spell's owner"));
    }

    /** Casts a targeted creature spell which merges with its target as it resolves. */
    public static AlternateHandCast mutate(String manaCost, TargetFilter targetFilter) {
        return new AlternateHandCast(new ManaCastingCost(manaCost), List.of(), Set.of(), null,
                false, false, false, false, false, targetFilter,
                false, false, true);
    }

    /**
     * {@code card} as a spell that pays this cost has it: a runtime copy whose targets {@link #alternateTargetFilter()}
     * judges (CR 702.148a, 702.140a), the live card being frozen, or {@code card} itself when this cost changes no
     * target.
     */
    public Card withAlternateTargets(Card card) {
        if (alternateTargetFilter == null) {
            return card;
        }
        Card copy = card.createRuntimeCopy();
        copy.setCastTimeTargetFilter(alternateTargetFilter);
        return copy;
    }
}
