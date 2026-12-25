package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * The number of distinct counter kinds among permanents controlled by the amount's controller that match
 * {@code filter} ({@code null}: any).
 */
public record DistinctCounterKindsAmongControlledPermanents(PermanentPredicate filter) implements DynamicAmount {
}
