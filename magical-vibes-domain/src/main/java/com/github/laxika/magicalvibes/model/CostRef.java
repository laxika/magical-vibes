package com.github.laxika.magicalvibes.model;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Comparator;
import java.util.Map;

/**
 * Which cost a {@link CostPayment} pays: a {@link CostId}, a kind of cost each cast route maps onto its own costs, or a
 * {@link CostKey}, one cost the engine lists for the cast. Both stand side by side while the payments move from the
 * ids to the keys.
 *
 * <p>On the wire a {@link CostId} is its name and a {@link CostKey} an object of its components, its
 * {@code alternative} -1 when left out ({@link #fromJson}).
 */
public sealed interface CostRef permits CostId, CostKey {

    /**
     * A fixed order of every cost: the ids in declaration order, then the keys by group, part and alternative. A
     * request's payments are kept in it, so two requests naming the same payments are equal.
     */
    Comparator<CostRef> ORDER = Comparator.<CostRef>comparingInt(ref -> ref instanceof CostId ? 0 : 1)
            .thenComparing(ref -> ref instanceof CostId id ? id.ordinal() : 0, Comparator.naturalOrder())
            .thenComparing(ref -> ref instanceof CostKey key ? key.group().ordinal() : 0, Comparator.naturalOrder())
            .thenComparingInt(ref -> ref instanceof CostKey key ? key.part() : 0)
            .thenComparingInt(ref -> ref instanceof CostKey key ? key.alternative() : 0);

    /**
     * The cost a wire value names: a string is a {@link CostId}'s name, an object a {@link CostKey}'s
     * {@code group}, {@code part} and {@code alternative} (-1 when left out).
     *
     * @throws IllegalArgumentException when the value names no cost
     */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    static CostRef fromJson(Object value) {
        if (value instanceof String name) {
            return CostId.valueOf(name);
        }
        if (value instanceof Map<?, ?> fields && fields.get("group") instanceof String group) {
            return new CostKey(CostKey.Group.valueOf(group), intField(fields, "part", null),
                    intField(fields, "alternative", -1));
        }
        throw new IllegalArgumentException("Not a cost: " + value);
    }

    private static int intField(Map<?, ?> fields, String name, Integer absent) {
        Object value = fields.get(name);
        if (value == null && absent != null) {
            return absent;
        }
        if (value instanceof Integer number) {
            return number;
        }
        throw new IllegalArgumentException("A cost key's " + name + " is a whole number: " + value);
    }
}
