package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

/**
 * "That creature enters with an additional [counter] on it": gives the creature spell that caused the resolving
 * spell-cast trigger {@code amount} additional {@code counterType} counters as its permanent enters. The amount is
 * evaluated as this effect resolves, relative to the trigger's source, or, when {@code countedOnEntry} is set, as the
 * permanent enters (Torgal, A Fine Hound).
 *
 * <p>The grant belongs to that spell's stack object, so it is gone once the spell is countered, and neither a copy of
 * the spell nor a later cast of its card gets it. The permanent enters with these counters together with all its
 * other entry counters, in one event.
 */
public record GrantAdditionalCounterToTriggeringCreatureSpellEffect(CounterType counterType, DynamicAmount amount,
                                                                     boolean countedOnEntry)
        implements CardEffect {

    public GrantAdditionalCounterToTriggeringCreatureSpellEffect {
        if (counterType == null) {
            throw new IllegalArgumentException("Counter type is required");
        }
        if (amount == null) {
            throw new IllegalArgumentException("Counter amount is required");
        }
    }

    public GrantAdditionalCounterToTriggeringCreatureSpellEffect(CounterType counterType, DynamicAmount amount) {
        this(counterType, amount, false);
    }

    public GrantAdditionalCounterToTriggeringCreatureSpellEffect(CounterType counterType, int count) {
        this(counterType, fixed(count), false);
    }

    private static DynamicAmount fixed(int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("Counter count must be positive");
        }
        return new Fixed(count);
    }
}
