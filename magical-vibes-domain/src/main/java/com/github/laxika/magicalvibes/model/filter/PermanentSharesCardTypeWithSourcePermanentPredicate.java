package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches permanents that share a permanent card type with the permanent carried in
 * {@link FilterContext#sourcePermanentSnapshot()}.
 */
public record PermanentSharesCardTypeWithSourcePermanentPredicate() implements PermanentRelationPredicate {
}
