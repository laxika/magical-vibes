package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * Static effect: "this creature can't attack [or block] unless its controller pays [a cost]", an additional cost
 * determined and locked in as attackers or blockers are declared (CR 508.1h, 509.1d) and paid then (CR 508.1j,
 * 509.1f). The player is never required to pay it to obey a requirement (CR 508.1d, 509.1c).
 *
 * <p>The cost is either generic mana ({@code amount}) or a non-mana cost object ({@code cost}), never both:
 * <ul>
 *   <li>{@code amount} is read from the creature as the declaration is made ({@code CountersOnSource(PLUS_ONE_PLUS_ONE)}:
 *       "{1} for each +1/+1 counter on it", Myr Prototype, Phyrexian Marauder; a Cleric count for Whipgrass
 *       Entangler's grant). A block cost with no {@code attackerFilter} is paid once for the creature however many
 *       attackers it blocks ({@code GameQueryService.getPerCreatureBlockTax}); with one ("can't block creatures with
 *       power 3 or greater unless you pay {1}", Hipparion) it is paid for each matching attacker it blocks.</li>
 *   <li>{@code cost} is a {@link TapMultiplePermanentsCost} (attack or block: "unless you tap an untapped creature you
 *       control not declared as an attacking or blocking creature this combat", Hollow Warrior; a creature declared
 *       this combat can never pay it) or a {@link ReturnPermanentToHandCost} the controller's own permanents pay
 *       (attack only: "unless you return an enchantment you control to its owner's hand", Floodtide Serpent), or a
 *       {@link SacrificePermanentCost} of an exact count (attack only: "unless you sacrifice two Islands",
 *       Leviathan). Each is validated, and the attackers and blockers that can't pay them are left out of the choices,
 *       by {@code CombatCostPaymentService}, which pays them at declaration.</li>
 * </ul>
 *
 * <p>With {@code creatures} the effect is not the creature's own ability but a rule its source permanent imposes on
 * every creature matching it, whoever controls them ("Green creatures can't attack unless their controller sacrifices
 * a land of their choice for each green creature they control that's attacking", Flooded Woodlands): each matching
 * attacker adds the cost once, it is read only from the source's static effects, and a creature losing its abilities
 * doesn't escape it. Only a non-mana cost has this form.
 *
 * @param amount         the generic mana to pay, evaluated with the creature as the source; {@code null} with a
 *                       {@code cost}
 * @param cost           the non-mana cost to pay; {@code null} with an {@code amount}
 * @param side           whether attacking, blocking or both cost it
 * @param attackerFilter for a mana block cost, the attackers whose blocking costs it; {@code null} for every attacker
 * @param creatures      the creatures the source's rule charges; {@code null} for the creature that has the effect
 */
public record CantAttackOrBlockUnlessPaysEffect(DynamicAmount amount, CostEffect cost, Side side,
                                                PermanentPredicate attackerFilter, PermanentPredicate creatures)
        implements AttackCostEffect, BlockCostEffect {

    /** Which declarations the cost applies to. */
    public enum Side {
        ATTACK, BLOCK, ATTACK_OR_BLOCK;

        public boolean attacks() {
            return this != BLOCK;
        }

        public boolean blocks() {
            return this != ATTACK;
        }
    }

    public CantAttackOrBlockUnlessPaysEffect {
        Objects.requireNonNull(side, "side");
        if ((amount == null) == (cost == null)) {
            throw new IllegalArgumentException("Exactly one of a mana amount and a non-mana cost is paid");
        }
        if (attackerFilter != null && (side != Side.BLOCK || cost != null)) {
            throw new IllegalArgumentException("Only a mana block cost names the attackers it applies to");
        }
        if (creatures != null && cost == null) {
            throw new IllegalArgumentException("Only a non-mana cost is charged to every matching creature");
        }
        if (cost instanceof TapMultiplePermanentsCost tap) {
            if (!(tap.count() instanceof Fixed)) {
                throw new IllegalArgumentException("A combat tap cost taps a fixed number of permanents");
            }
        } else if (cost instanceof ReturnPermanentToHandCost toHand) {
            if (side != Side.ATTACK || toHand.anyController() || toHand.anyNumber()) {
                throw new IllegalArgumentException("A combat return cost is an attack cost of the payer's own permanents");
            }
        } else if (cost instanceof SacrificePermanentCost sacrifice) {
            if (side != Side.ATTACK || !sacrifice.exactCount() || sacrifice.optional() || sacrifice.excludeSource()) {
                throw new IllegalArgumentException("A combat sacrifice cost is an attack cost of an exact count");
            }
        } else if (cost != null) {
            throw new IllegalArgumentException("No declaration payment for " + cost.getClass().getSimpleName());
        }
    }

    /** "This creature can't attack or block unless you pay {@code amount}." */
    public CantAttackOrBlockUnlessPaysEffect(DynamicAmount amount) {
        this(amount, null, Side.ATTACK_OR_BLOCK, null, null);
    }

    public CantAttackOrBlockUnlessPaysEffect(int amount) {
        this(new Fixed(amount));
    }

    /** "This creature can't attack unless you pay {@code amount}." */
    public static CantAttackOrBlockUnlessPaysEffect attacking(DynamicAmount amount) {
        return new CantAttackOrBlockUnlessPaysEffect(amount, null, Side.ATTACK, null, null);
    }

    /** "This creature can't block [attackers matching {@code attackerFilter}] unless you pay {@code amount}." */
    public static CantAttackOrBlockUnlessPaysEffect blocking(DynamicAmount amount, PermanentPredicate attackerFilter) {
        return new CantAttackOrBlockUnlessPaysEffect(amount, null, Side.BLOCK, attackerFilter, null);
    }

    /** "This creature can't [attack / block / attack or block] unless you [non-mana {@code cost}]." */
    public static CantAttackOrBlockUnlessPaysEffect paying(CostEffect cost, Side side) {
        return new CantAttackOrBlockUnlessPaysEffect(null, Objects.requireNonNull(cost, "cost"), side, null, null);
    }

    /**
     * "{@code creatures} can't [attack / block] unless their controller [non-mana {@code cost}] for each of them",
     * imposed by the source permanent on every matching creature (Flooded Woodlands).
     */
    public static CantAttackOrBlockUnlessPaysEffect creaturesPaying(PermanentPredicate creatures, CostEffect cost,
                                                                    Side side) {
        return new CantAttackOrBlockUnlessPaysEffect(null, Objects.requireNonNull(cost, "cost"), side, null,
                Objects.requireNonNull(creatures, "creatures"));
    }

    /** Whether declaring the creature that has this effect on {@code attacking}'s side costs its non-mana {@link #cost()}. */
    public boolean nonManaCostOf(boolean attacking) {
        return creatures == null && chargesSide(attacking);
    }

    /** Whether this source's rule charges a matching creature declared on {@code attacking}'s side its non-mana cost. */
    public boolean chargesCreaturesOn(boolean attacking) {
        return creatures != null && chargesSide(attacking);
    }

    private boolean chargesSide(boolean attacking) {
        return cost != null && (attacking ? side.attacks() : side.blocks());
    }

    @Override
    public int attackCost(Permanent creature) {
        return side.attacks() ? fixedAmount() : 0;
    }

    @Override
    public int blockCost(Permanent blocker, int attackerPower) {
        return side.blocks() ? fixedAmount() : 0;
    }

    @Override
    public DynamicAmount dynamicAttackCost() {
        return side.attacks() ? amount : null;
    }

    @Override
    public DynamicAmount dynamicBlockCost() {
        return side.blocks() ? amount : null;
    }

    private int fixedAmount() {
        return amount instanceof Fixed fixed ? fixed.value() : 0;
    }
}
