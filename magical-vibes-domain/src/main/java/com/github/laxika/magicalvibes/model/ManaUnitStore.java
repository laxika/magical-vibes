package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * The mana units in a {@link ManaPool}: a count per {@link ManaUnit}, kept in the order each unit kind
 * first arrived. Spending a color takes the shortest-lived unit of that color first, oldest first
 * among equally long-lived ones, so the mana that would last longer stays in the pool.
 */
final class ManaUnitStore {

    private static final Comparator<ManaUnit> SPEND_ORDER = Comparator.comparing(ManaUnit::expiry);

    private LinkedHashMap<ManaUnit, Integer> counts = new LinkedHashMap<>();

    ManaUnitStore() {
    }

    ManaUnitStore(ManaUnitStore source) {
        counts.putAll(source.counts);
    }

    void add(ManaUnit unit, int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Cannot add a negative amount of mana: " + amount);
        }
        if (amount > 0) {
            counts.merge(unit, amount, Integer::sum);
        }
    }

    /** Adds {@code delta} plain units of {@code color} when positive, spends {@code -delta} of that color when negative. */
    void adjust(ManaColor color, int delta) {
        if (delta > 0) {
            add(ManaUnit.plain(color), delta);
        } else if (delta < 0) {
            spend(color, -delta);
        }
    }

    /** Adds or spends mana of {@code color} until exactly {@code amount} of it remains. */
    void setCount(ManaColor color, int amount) {
        adjust(color, amount - count(color));
    }

    /**
     * Spends {@code amount} mana of {@code color}, shortest-lived units first.
     *
     * @throws IllegalStateException if the pool holds less mana of that color
     */
    void spend(ManaColor color, int amount) {
        if (amount > count(color)) {
            throw new IllegalStateException("Cannot spend " + amount + " " + color + " mana from a pool holding "
                    + count(color));
        }
        List<ManaUnit> candidates = new ArrayList<>();
        for (ManaUnit unit : counts.keySet()) {
            if (unit.color() == color) {
                candidates.add(unit);
            }
        }
        candidates.sort(SPEND_ORDER);
        int remaining = amount;
        for (ManaUnit unit : candidates) {
            if (remaining == 0) {
                break;
            }
            remaining -= take(unit, remaining);
        }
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

    int count(ManaColor color) {
        int total = 0;
        for (Map.Entry<ManaUnit, Integer> entry : counts.entrySet()) {
            if (entry.getKey().color() == color) {
                total += entry.getValue();
            }
        }
        return total;
    }

    int count(ManaColor color, ManaExpiry expiry) {
        return counts.getOrDefault(new ManaUnit(color, expiry), 0);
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
}
