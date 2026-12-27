package com.github.laxika.magicalvibes.model.filter;

/** A predicate made of others, or that asks nothing: all of, any of, not, true. */
public sealed interface CombinedPermanentPredicate extends PermanentPredicate permits
        PermanentAllOfPredicate,
        PermanentAnyOfPredicate,
        PermanentNotPredicate,
        PermanentTruePredicate {
}
