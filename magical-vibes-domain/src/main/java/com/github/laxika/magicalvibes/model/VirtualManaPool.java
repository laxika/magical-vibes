package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;

/**
 * A mana pool used by the AI for planning purposes. Extends {@link ManaPool} with
 * tracking for over-counted mana from sources whose mana abilities are mutually
 * exclusive (only one ability activates per tap).
 * <p>
 * When building a virtual pool, a source with multiple free-tap mana abilities
 * (e.g. a dual land producing R or G, a pain land producing C, R, or G) contributes
 * mana for <em>all</em> of its ability colors, but can only be tapped once. Two
 * forms of over-counting are tracked:
 * <ul>
 *     <li>{@code flexibleOvercount} &mdash; the inflation of {@link #getTotal()}
 *         across all sources. Each source inflates the total by
 *         {@code (sum of amounts across abilities) - (max amount from any single ability)}.</li>
 *     <li>{@code perColorOvercount} &mdash; the inflation of {@link #get(ManaColor)}
 *         per color. Only non-zero when a single source has multiple abilities
 *         producing the same color; for typical duals and pain lands this is 0.</li>
 * </ul>
 * The overrides of {@link #get(ManaColor)} and {@link #getTotal()} subtract these
 * corrections so that {@link ManaCost#canPay} sees the actual realizable mana. Mana with a spending restriction has
 * corrections of its own ({@link #getRestrictedOvercount}, {@link #getSharedOvercount}), one pair for each restriction.
 */
public class VirtualManaPool extends ManaPool {

    private int flexibleOvercount;
    private final EnumMap<ManaColor, Integer> perColorOvercount;
    private final Map<ManaRestriction, Integer> restrictedOvercount = new HashMap<>();
    private final Map<ManaRestriction, Integer> sharedOvercount = new HashMap<>();
    private int creatureManaOvercount;
    private boolean upperBound;

    public VirtualManaPool() {
        super();
        this.perColorOvercount = new EnumMap<>(ManaColor.class);
    }

    /** {@inheritDoc} The over-counts are copied too, so it promises no more than this pool does. */
    @Override
    public VirtualManaPool copy() {
        VirtualManaPool copy = new VirtualManaPool();
        StateCopier.fill(VirtualManaPool.class, this, copy);
        return copy;
    }

    /**
     * Adds the mana of a source that can make any one of {@code outputs}: every one of them, with the over-count that
     * leaves only what one of them gives.
     */
    public void addOneOf(List<Map<ManaUnit, Integer>> outputs) {
        if (outputs.size() == 1) {
            outputs.getFirst().forEach(this::add);
        } else {
            addOneOf(outputs, null, null);
        }
    }

    /**
     * As {@link #addOneOf(List)}, for outputs made of this pool's own mana: the one at an index takes as much of it as
     * {@code taken} has there. {@code instead}, part of what is taken, is the mana the source gives without any of them.
     * The totals rise only by what is gained and never fall, as none of the outputs need be made.
     */
    public void addOneOf(List<Map<ManaUnit, Integer>> outputs, List<Integer> taken, ManaPool instead) {
        Totals sum = new Totals();
        Totals most = new Totals();
        Map<ManaRestriction, Integer> mostGained = new HashMap<>();
        int plainGained = 0;
        for (int i = 0; i < outputs.size(); i++) {
            int takes = taken == null ? 0 : taken.get(i);
            Totals made = new Totals();
            outputs.get(i).forEach((unit, amount) -> {
                add(unit, amount);
                made.add(unit, amount);
            });
            sum.combine(made, Integer::sum);
            most.combine(made, Math::max);
            plainGained = Math.max(plainGained, made.plain - takes);
            made.restricted.forEach((restriction, amount) ->
                    mostGained.merge(restriction, amount + made.plain - takes, Math::max));
        }
        addFlexibleOvercount(sum.plain - plainGained);
        sum.byColor.forEach((color, amount) -> {
            int own = instead == null ? 0 : instead.get(color);
            addPerColorOvercount(color, own + amount - Math.max(own, most.byColor.get(color)));
        });
        addCreatureManaOvercount(sum.creature - most.creature);
        for (Map.Entry<ManaRestriction, Integer> made : sum.restricted.entrySet()) {
            ManaRestriction restriction = made.getKey();
            int alone = most.restricted.get(restriction);
            restrictedOvercount.merge(restriction, made.getValue() - alone, Integer::sum);
            sharedOvercount.merge(restriction,
                    plainGained + alone - Math.max(plainGained, mostGained.get(restriction)), Integer::sum);
            markUpperBound();
        }
    }

    /** How much mana one or more outputs of a source make, by what the pool's corrections tell apart. */
    private static final class Totals {

        private int plain;
        private int creature;
        private final EnumMap<ManaColor, Integer> byColor = new EnumMap<>(ManaColor.class);
        private final Map<ManaRestriction, Integer> restricted = new HashMap<>();

        private void add(ManaUnit unit, int amount) {
            if (unit.isUnrestricted()) {
                plain += amount;
                byColor.merge(unit.color(), amount, Integer::sum);
            } else {
                restricted.merge(unit.restriction(), amount, Integer::sum);
            }
            if (unit.has(ManaSourceTrait.CREATURE)) {
                creature += amount;
            }
        }

        private void combine(Totals other, IntBinaryOperator how) {
            plain = how.applyAsInt(plain, other.plain);
            creature = how.applyAsInt(creature, other.creature);
            other.byColor.forEach((color, amount) -> byColor.merge(color, amount, how::applyAsInt));
            other.restricted.forEach((restriction, amount) -> restricted.merge(restriction, amount, how::applyAsInt));
        }
    }

    @Override
    public int getMostMana() {
        return getTotal() + getMostBesidesPlain(restriction -> true);
    }

    /** The most mana whose restriction {@code spendable} accepts that there is besides all the unrestricted mana. */
    public int getMostBesidesPlain(Predicate<ManaRestriction> spendable) {
        int most = 0;
        for (ManaRestriction restriction : getUnitRestrictions()) {
            if (spendable.test(restriction)) {
                most += Math.max(0, getRestrictedManaTotal(restriction::equals) - getRestrictedOvercount(restriction)
                        - getSharedOvercount(restriction));
            }
        }
        return most;
    }

    @Override
    public int getRestrictedOvercount(ManaRestriction restriction) {
        return restrictedOvercount.getOrDefault(restriction, 0);
    }

    @Override
    public int getSharedOvercount(ManaRestriction restriction) {
        return sharedOvercount.getOrDefault(restriction, 0);
    }

    public void addFlexibleOvercount(int amount) {
        flexibleOvercount += amount;
    }

    @Override
    public int getFlexibleOvercount() {
        return flexibleOvercount;
    }

    /** Marks this pool as holding mana that not every payment can have at once, whatever its totals say. */
    public void markUpperBound() {
        upperBound = true;
    }

    /** Also true when a source counts once for each of its options, which the totals alone don't tell apart. */
    @Override
    public boolean isUpperBound() {
        return upperBound || flexibleOvercount > 0;
    }

    public void addPerColorOvercount(ManaColor color, int amount) {
        if (amount <= 0) {
            return;
        }
        perColorOvercount.merge(color, amount, Integer::sum);
    }

    @Override
    public int getPerColorOvercount(ManaColor color) {
        return perColorOvercount.getOrDefault(color, 0);
    }

    /**
     * Returns the effective amount of the given color available for payment, correcting
     * for mutually-exclusive abilities on the same source that contribute to this color.
     * For sources where every ability produces a different color (typical dual/pain land),
     * the correction is 0 and this matches the raw added amount.
     */
    @Override
    public int get(ManaColor color) {
        return Math.max(0, super.get(color) - getPerColorOvercount(color));
    }

    /**
     * Returns the total mana adjusted for over-counting from mutually-exclusive
     * mana abilities. Each source contributes {@code max ability amount} to the
     * effective total, not the sum of all its abilities.
     */
    @Override
    public int getTotal() {
        return Math.max(0, super.getTotal() - flexibleOvercount);
    }

    public void addCreatureManaOvercount(int amount) {
        if (amount <= 0) {
            return;
        }
        creatureManaOvercount += amount;
    }

    /**
     * For creature mana, the counterpart of {@link #getTotal()}: a mana creature whose options are
     * mutually exclusive (one tapping for a mana of any color) is tagged as creature mana in every
     * color it could make, so the uncorrected sum would report a single tap as five mana.
     * Paying a cost from creature mana only reads this total, so it needs the same correction.
     */
    @Override
    public int getSourceManaTotal(ManaSourceTrait trait) {
        int total = super.getSourceManaTotal(trait);
        return trait == ManaSourceTrait.CREATURE ? Math.max(0, total - creatureManaOvercount) : total;
    }
}
