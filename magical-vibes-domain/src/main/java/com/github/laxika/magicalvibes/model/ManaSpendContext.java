package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * What a mana payment is for, built once per payment by the engine and handed to {@link ManaCost}'s
 * {@code canPay}/{@code pay}. It says which restricted mana the payment may spend and how mana may be spent
 * on it; {@link ManaCost} needs no engine services to read it.
 *
 * @param purpose              what kind of payment this is
 * @param source               the spell's card or the ability's source card, or {@code null} when the payment has
 *                             none
 * @param acceptedRestrictions the restrictions of restricted mana units this payment may spend, because what is paid
 *                             for meets them (CR 106.6)
 * @param permissions          the permissions to spend mana as though it were mana of another color or type that
 *                             apply to this payment (CR 609.4b)
 * @param cost                 the shape of the cost being paid, which mana restricted to costs of a shape is judged
 *                             by
 * @param firingRiders         the riders that fire for what is paid for, so mana carrying them is spent first and
 *                             mana carrying riders that don't fire last
 */
public record ManaSpendContext(Purpose purpose,
                               Card source,
                               Set<ManaRestriction> acceptedRestrictions,
                               ManaSpendPermissions permissions,
                               CostShape cost,
                               Set<ManaRider> firingRiders) {

    /** A payment with no restricted mana and no spending permission. */
    public static final ManaSpendContext NONE = new ManaSpendContext(Purpose.OTHER, null, Set.of(),
            ManaSpendPermissions.NONE, CostShape.NONE, Set.of());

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
        /** A cost to attack or to block (CR 508.1h, 509.1d). */
        COMBAT_COST,
        /** A payment that doesn't say what it pays for: it spends no mana restricted to some payments. */
        OTHER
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
        acceptedRestrictions = acceptedRestrictions == null || acceptedRestrictions.isEmpty() ? Set.of()
                : Set.copyOf(acceptedRestrictions);
        permissions = permissions == null ? ManaSpendPermissions.NONE : permissions;
        cost = cost == null ? CostShape.NONE : cost;
        firingRiders = firingRiders == null || firingRiders.isEmpty() ? Set.of() : Set.copyOf(firingRiders);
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
        return new ManaSpendContext(newPurpose, newSource, acceptedRestrictions, permissions, cost, firingRiders);
    }

    /**
     * Whether this payment may spend mana units carrying {@code restriction}: when it accepts them by name, when the
     * restriction accepts any payment of a cost of this payment's shape (see {@link ManaPaymentPredicate#acceptsCost}),
     * or when the restriction accepts every payment of this payment's kind (see {@link ManaPaymentPredicate#acceptsEvery});
     * a payment that doesn't say what it pays for ({@link Purpose#OTHER}) is of no kind.
     */
    public boolean accepts(ManaRestriction restriction) {
        if (acceptedRestrictions.contains(restriction)) {
            return true;
        }
        if (!(restriction instanceof ManaRestriction.UnitRestriction unit)) {
            return false;
        }
        return unit.payments().acceptsCost(cost)
                || purpose != Purpose.OTHER && unit.payments().acceptsEvery(purpose);
    }

    /** This context also accepting mana units carrying any of {@code restrictions}. */
    public ManaSpendContext acceptingRestrictions(Set<? extends ManaRestriction> restrictions) {
        if (acceptedRestrictions.containsAll(restrictions)) {
            return this;
        }
        Set<ManaRestriction> more = new HashSet<>(acceptedRestrictions);
        more.addAll(restrictions);
        return new ManaSpendContext(purpose, source, more, permissions, cost, firingRiders);
    }

    /** This context paying a cost of {@code newCost}'s shape as well as its own. */
    public ManaSpendContext withCost(CostShape newCost) {
        CostShape combined = cost.or(newCost);
        return combined.equals(cost) ? this : new ManaSpendContext(purpose, source, acceptedRestrictions,
                permissions, combined, firingRiders);
    }

    /** This context with every mana also spendable as {@code spending} allows. */
    public ManaSpendContext withSpending(AnyManaSpending spending) {
        return withPermissions(ManaSpendPermissions.of(spending));
    }

    /** This context with {@code more} permissions as well as its own. */
    public ManaSpendContext withPermissions(ManaSpendPermissions more) {
        ManaSpendPermissions combined = permissions.or(more);
        return combined == permissions ? this : new ManaSpendContext(purpose, source, acceptedRestrictions,
                combined, cost, firingRiders);
    }

    /** This context with {@code riders} as the riders that fire for what is paid for. */
    public ManaSpendContext withFiringRiders(Set<ManaRider> riders) {
        return new ManaSpendContext(purpose, source, acceptedRestrictions, permissions, cost, riders);
    }
}
