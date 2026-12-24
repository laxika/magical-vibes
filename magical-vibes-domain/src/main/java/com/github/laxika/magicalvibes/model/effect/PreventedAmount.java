package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

import java.util.Objects;

/**
 * How much of the damage it applies to an effect prevents. {@link All}, {@link Next} and {@link OfTheWhole} are about all the
 * damage a recipient is dealt at once; every other form is about one source's damage ("if a source would deal damage to you,
 * prevent N of that damage"), so combat damage of several sources is judged source by source (CR 615.10).
 */
public sealed interface PreventedAmount {

    /** "Prevent all damage that would be dealt". */
    record All() implements PreventedAmount {
    }

    /**
     * "Prevent the next {@code amount} damage", evaluated as the spell or ability resolves (CR 615.7).
     *
     * @param inTotal whether it is one shield for all of its recipients ("to you and/or permanents you control") rather
     *                than one for each (CR 615.11)
     */
    record Next(DynamicAmount amount, boolean inTotal) implements PreventedAmount {

        public Next {
            Objects.requireNonNull(amount, "amount");
        }
    }

    /** "The next time a source would deal damage, prevent {@code ofIt}" (CR 615.8): all or part of it, once. */
    record NextTime(PreventedAmount ofIt) implements PreventedAmount {

        public NextTime {
            Objects.requireNonNull(ofIt, "ofIt");
        }
    }

    /** "Prevent {@code amount} of that damage", evaluated as the damage would be dealt. */
    record Of(DynamicAmount amount) implements PreventedAmount {

        public Of {
            Objects.requireNonNull(amount, "amount");
        }
    }

    /** "For each 1 damage that would be dealt ..., prevent that 1 damage", up to {@code amount} of all dealt at once. */
    record OfTheWhole(DynamicAmount amount) implements PreventedAmount {

        public OfTheWhole {
            Objects.requireNonNull(amount, "amount");
        }
    }

    /** "Prevent all but {@code left} of that damage". */
    record AllBut(int left) implements PreventedAmount {
    }

    /** "Prevent half that damage, rounded up". */
    record HalfRoundedUp() implements PreventedAmount {
    }

    /** "Prevent half that damage, rounded down". */
    record HalfRoundedDown() implements PreventedAmount {
    }

    /** "If a source would deal {@code limit} or less damage, prevent that damage". */
    record AllOfAtMost(int limit) implements PreventedAmount {
    }
}
