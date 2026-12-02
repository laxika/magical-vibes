package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;

/**
 * "As this enters, remove all counters from [permanents]. It enters with {@code multiplier} [kind] counters for each
 * counter removed this way": an as-enters replacement effect (CR 614.1c) asked by {@code PreEntryChoiceSupport} before
 * the permanent enters, over the permanents already on the battlefield that match {@code filter}.
 *
 * <p>{@code anyNumber} is "from any number of" (Sin, Unending Cataclysm): the controller chooses which; otherwise
 * every matching permanent loses its counters, with no choice ("from all permanents", Thief of Blood:
 * {@link #fromAllPermanents}).</p>
 */
public record RemoveAllCountersAsEntersForCountersEffect(PermanentPredicate filter, boolean anyNumber,
                                                         CounterType counterType, int multiplier)
        implements ReplacementEffect {

    /** "Remove all counters from all permanents. It enters with a [kind] counter for each counter removed this way." */
    public static RemoveAllCountersAsEntersForCountersEffect fromAllPermanents(CounterType counterType) {
        return new RemoveAllCountersAsEntersForCountersEffect(new PermanentTruePredicate(), false, counterType, 1);
    }

    /**
     * "Remove all counters from any number of [permanents matching {@code filter}]. It enters with {@code multiplier}
     * [kind] counters for each counter removed this way."
     */
    public static RemoveAllCountersAsEntersForCountersEffect fromAnyNumberOf(PermanentPredicate filter,
                                                                            CounterType counterType, int multiplier) {
        return new RemoveAllCountersAsEntersForCountersEffect(filter, true, counterType, multiplier);
    }
}
