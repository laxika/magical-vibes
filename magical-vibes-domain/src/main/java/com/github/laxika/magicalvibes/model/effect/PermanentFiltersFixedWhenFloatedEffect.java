package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.function.UnaryOperator;

/**
 * A static rule whose permanent filter may read a value the resolution chose ("creatures of that color", "creatures
 * that player controls"): as {@link ApplyRuleToPermanentEffect} floats it, the choice is written into the filter
 * (CR 608.2h), since the floating copy has no stack entry to read later. Printed on a permanent, the same record keeps its
 * filter.
 */
public interface PermanentFiltersFixedWhenFloatedEffect extends CardEffect {

    /** This rule with its permanent filter replaced by {@code fix}'s answer for it. */
    CardEffect withFiltersFixed(UnaryOperator<PermanentPredicate> fix);
}
