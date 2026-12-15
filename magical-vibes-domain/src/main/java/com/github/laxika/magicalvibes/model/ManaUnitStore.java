package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * The mana units in a {@link ManaPool}: a count per {@link ManaUnit}, kept in the order each unit kind
 * first arrived.
 *
 * <p>When a payment spends a color without saying which unit, {@link #spendOrder(Set)} picks it:
 * <ol>
 *     <li>the shortest-lived unit first, so the mana that would last longer stays in the pool;</li>
 *     <li>then mana whose source is recorded (snow, Treasure, a basic land, ...) before mana with nothing
 *         recorded;</li>
 *     <li>mana produced by a creature or by a life-loss ability, and mana carrying a trait the payment
 *         keeps for later (snow during an {S} payment), last, because only that mana can pay a cost that
 *         demands it;</li>
 *     <li>oldest first among otherwise equal units.</li>
 * </ol>
 */
final class ManaUnitStore {

    /** Traits whose mana is spent after all other mana of its color. */
    private static final Set<ManaSourceTrait> SPENT_LAST = EnumSet.of(
            ManaSourceTrait.CREATURE, ManaSourceTrait.LIFE_LOSS_ABILITY);

    private LinkedHashMap<ManaUnit, Integer> counts = new LinkedHashMap<>();

    ManaUnitStore() {
    }

    ManaUnitStore(ManaUnitStore source) {
        counts.putAll(source.counts);
    }

    /**
     * The order in which spending picks among units that could all pay, as described on the class.
     *
     * @param keptTraits traits whose mana this payment keeps for later
     */
    static Comparator<ManaUnit> spendOrder(Set<ManaSourceTrait> keptTraits) {
        return Comparator.comparing(ManaUnit::expiry)
                .thenComparingInt(unit -> spendTier(unit, keptTraits));
    }

    private static int spendTier(ManaUnit unit, Set<ManaSourceTrait> keptTraits) {
        for (ManaSourceTrait trait : unit.provenance().traits()) {
            if (SPENT_LAST.contains(trait) || keptTraits.contains(trait)) {
                return 2;
            }
        }
        return unit.provenance().isNone() ? 1 : 0;
    }

    void add(ManaUnit unit, int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Cannot add a negative amount of mana: " + amount);
        }
        if (amount > 0) {
            counts.merge(unit, amount, Integer::sum);
        }
    }

    /**
     * Adds {@code delta} plain units of {@code color} when positive, withdraws {@code -delta} of that color
     * (see {@link #withdraw}) when negative.
     */
    void adjust(ManaColor color, int delta) {
        if (delta > 0) {
            add(ManaUnit.plain(color), delta);
        } else if (delta < 0) {
            withdraw(color, -delta);
        }
    }

    /** Adds or withdraws mana of {@code color} until exactly {@code amount} of it remains. */
    void setCount(ManaColor color, int amount) {
        adjust(color, amount - count(color));
    }

    /**
     * Takes back {@code amount} mana of {@code color} that was put in as plain units, such as restricted mana
     * lent to a payment: plain units of the color go first, then the rest in {@link #spendOrder(Set) spend
     * order}.
     *
     * @return the units taken
     * @throws IllegalStateException if the pool holds less mana of that color
     */
    Map<ManaUnit, Integer> withdraw(ManaColor color, int amount) {
        requireAvailable(color, amount);
        Map<ManaUnit, Integer> taken = new LinkedHashMap<>();
        ManaUnit plain = ManaUnit.plain(color);
        int plainTaken = take(plain, amount);
        if (plainTaken > 0) {
            taken.put(plain, plainTaken);
        }
        if (plainTaken < amount) {
            spend(unit -> unit.color() == color, spendOrder(Set.of()), amount - plainTaken)
                    .forEach((unit, n) -> taken.merge(unit, n, Integer::sum));
        }
        return taken;
    }

    /**
     * Spends {@code amount} units matching {@code filter}, picking them in {@code order}.
     *
     * @return the units spent
     * @throws IllegalStateException if fewer units match
     */
    Map<ManaUnit, Integer> spend(Predicate<ManaUnit> filter, Comparator<ManaUnit> order, int amount) {
        if (amount > count(filter)) {
            throw new IllegalStateException("Cannot spend " + amount + " mana from a pool holding "
                    + count(filter) + " that qualifies");
        }
        Map<ManaUnit, Integer> spent = new LinkedHashMap<>();
        int remaining = amount;
        for (ManaUnit unit : candidates(filter, order)) {
            if (remaining == 0) {
                break;
            }
            int taken = take(unit, remaining);
            if (taken > 0) {
                spent.put(unit, taken);
                remaining -= taken;
            }
        }
        return spent;
    }

    /** The unit kinds matching {@code filter}, in {@code order} (oldest first among equal ones). */
    List<ManaUnit> candidates(Predicate<ManaUnit> filter, Comparator<ManaUnit> order) {
        List<ManaUnit> candidates = new ArrayList<>();
        for (ManaUnit unit : counts.keySet()) {
            if (filter.test(unit)) {
                candidates.add(unit);
            }
        }
        candidates.sort(order);
        return candidates;
    }

    /** Removes up to {@code amount} of exactly {@code unit}, returning how many were removed. */
    int take(ManaUnit unit, int amount) {
        int available = counts.getOrDefault(unit, 0);
        int taken = Math.min(available, Math.max(0, amount));
        if (taken == available) {
            counts.remove(unit);
        } else if (taken > 0) {
            counts.put(unit, available - taken);
        }
        return taken;
    }

    /** Removes every unit matching {@code filter}, returning the units removed. */
    Map<ManaUnit, Integer> takeAll(Predicate<ManaUnit> filter) {
        Map<ManaUnit, Integer> taken = new LinkedHashMap<>();
        counts.entrySet().removeIf(entry -> {
            if (filter.test(entry.getKey())) {
                taken.put(entry.getKey(), entry.getValue());
                return true;
            }
            return false;
        });
        return taken;
    }

    private void requireAvailable(ManaColor color, int amount) {
        if (amount > count(color)) {
            throw new IllegalStateException("Cannot take " + amount + " " + color + " mana from a pool holding "
                    + count(color));
        }
    }

    int count(ManaColor color) {
        return count(unit -> unit.color() == color);
    }

    int count(ManaColor color, ManaExpiry expiry) {
        return count(unit -> unit.color() == color && unit.expiry() == expiry);
    }

    int count(Predicate<ManaUnit> filter) {
        int total = 0;
        for (Map.Entry<ManaUnit, Integer> entry : counts.entrySet()) {
            if (filter.test(entry.getKey())) {
                total += entry.getValue();
            }
        }
        return total;
    }

    int total() {
        int total = 0;
        for (int value : counts.values()) {
            total += value;
        }
        return total;
    }

    /** Every unit with its count, in arrival order. */
    Map<ManaUnit, Integer> asMap() {
        return Collections.unmodifiableMap(counts);
    }

    void addAll(ManaUnitStore other) {
        other.counts.forEach(this::add);
    }

    void clear() {
        counts.clear();
    }

    /** Rewrites every unit with {@code change}, merging units that become equal. */
    void replaceUnits(UnaryOperator<ManaUnit> change) {
        LinkedHashMap<ManaUnit, Integer> changed = new LinkedHashMap<>();
        counts.forEach((unit, amount) -> changed.merge(change.apply(unit), amount, Integer::sum));
        counts = changed;
    }

    /**
     * Rewrites up to {@code amount} units matching {@code filter}, newest unit kind first, with
     * {@code change}. Used to record a property of mana that has just been added.
     *
     * @return how many units were rewritten
     */
    int rewriteNewest(Predicate<ManaUnit> filter, UnaryOperator<ManaUnit> change, int amount) {
        List<ManaUnit> newestFirst = new ArrayList<>(counts.keySet());
        Collections.reverse(newestFirst);
        int remaining = Math.max(0, amount);
        for (ManaUnit unit : newestFirst) {
            if (remaining == 0) {
                break;
            }
            if (filter.test(unit)) {
                int taken = take(unit, remaining);
                add(change.apply(unit), taken);
                remaining -= taken;
            }
        }
        return Math.max(0, amount) - remaining;
    }
}
