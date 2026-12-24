package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

import java.util.Objects;

/**
 * How much of the damage it applies to an effect prevents. {@link All} and {@link Next} are about all the damage a
 * recipient is dealt at once; every other form is about one source's damage ("if a source would deal damage to you,
 * prevent N of that damage"), so combat damage of several sources is judged source by source (CR 615.10).
 */
public sealed interface PreventedAmount {

    /** "Prevent all damage that would be dealt". */
    record All() implements PreventedAmount {
    }

    /** "Prevent the next {@code amount} damage", evaluated as the spell or ability resolves (CR 615.7). */
    record Next(DynamicAmount amount) implements PreventedAmount {

        public Next {
            Objects.requireNonNull(amount, "amount");
        }
    }

    /** "The next time a source would deal damage, prevent that damage" (CR 615.8): all of it, once. */
    record NextTime() implements PreventedAmount {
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
