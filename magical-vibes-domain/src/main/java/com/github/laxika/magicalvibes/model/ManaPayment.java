package com.github.laxika.magicalvibes.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The mana units a payment spent from a pool, with a count per unit. Facts such as "snow mana was spent"
 * or "mana from a Treasure was spent" are read from it.
 *
 * @param units each spent unit with how many of it were spent, in the order they were spent
 */
public record ManaPayment(Map<ManaUnit, Integer> units) {

    /** A payment that spent nothing. */
    public static final ManaPayment NONE = new ManaPayment(Map.of());

    public ManaPayment {
        units = Collections.unmodifiableMap(new LinkedHashMap<>(units));
    }

    /** How much mana was spent. */
    public int total() {
        int total = 0;
        for (int amount : units.values()) {
            total += amount;
        }
        return total;
    }

    /** How much of the spent mana came from a source with {@code trait}. */
    public int count(ManaSourceTrait trait) {
        int total = 0;
        for (Map.Entry<ManaUnit, Integer> entry : units.entrySet()) {
            if (entry.getKey().has(trait)) {
                total += entry.getValue();
            }
        }
        return total;
    }

    /** How much mana of each color, and colorless mana, was spent; those with none are left out. */
    public EnumMap<ManaColor, Integer> countByColor() {
        EnumMap<ManaColor, Integer> byColor = new EnumMap<>(ManaColor.class);
        units.forEach((unit, amount) -> byColor.merge(unit.color(), amount, Integer::sum));
        return byColor;
    }

    /** How much mana of each color from a source with {@code trait} was spent; colors with none are left out. */
    public EnumMap<ManaColor, Integer> countByColor(ManaSourceTrait trait) {
        EnumMap<ManaColor, Integer> byColor = new EnumMap<>(ManaColor.class);
        units.forEach((unit, amount) -> {
            if (unit.has(trait)) {
                byColor.merge(unit.color(), amount, Integer::sum);
            }
        });
        return byColor;
    }

    /** How much of the spent mana each permanent watched by a spell-cast trigger produced. */
    public Map<UUID, Integer> spellCastTriggerSources() {
        Map<UUID, Integer> sources = new LinkedHashMap<>();
        units.forEach((unit, amount) -> {
            UUID sourceId = unit.provenance().spellCastTriggerSourceId();
            if (sourceId != null) {
                sources.merge(sourceId, amount, Integer::sum);
            }
        });
        return sources;
    }
}
