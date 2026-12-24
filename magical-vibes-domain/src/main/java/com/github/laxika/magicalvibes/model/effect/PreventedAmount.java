package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

import java.util.Objects;

/**
 * How much of the damage it applies to an effect prevents. Every form but {@link All} is about one source's damage ("if
 * a source would deal damage to you, prevent N of that damage"), so combat damage of several sources is judged source by
 * source (CR 615.10).
 */
public sealed interface PreventedAmount {

    /** "Prevent all damage that would be dealt". */
    record All() implements PreventedAmount {
    }

    /** "Prevent {@code amount} of that damage", evaluated as the damage would be dealt. */
    record Of(DynamicAmount amount) implements PreventedAmount {

        public Of {
            Objects.requireNonNull(amount, "amount");
        }
    }

    /** "Prevent all but {@code left} of that damage". */
    record AllBut(int left) implements PreventedAmount {
    }

    /** "Prevent half that damage, rounded up". */
    record HalfRoundedUp() implements PreventedAmount {
    }

    /** "If a source would deal {@code limit} or less damage, prevent that damage". */
    record AllOfAtMost(int limit) implements PreventedAmount {
    }
}
