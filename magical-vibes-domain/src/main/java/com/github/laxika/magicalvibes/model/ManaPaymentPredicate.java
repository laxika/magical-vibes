package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.ManaSpendContext.Purpose;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;

/**
 * The payments mana carrying a restriction may be spent on (CR 106.6), as a predicate over what a payment pays for
 * ({@link ManaPaidFor}). The engine's {@code ManaSpendRules} judges it against a payment it knows in full. A payment
 * that only says what kind it is is judged by {@link #acceptsEvery}: the mana may be spent on it only when the
 * predicate accepts every payment of that kind. A payment of kind {@link Purpose#OTHER} doesn't say what it pays for
 * and is judged as a spell, since nearly all of them are.
 */
public sealed interface ManaPaymentPredicate {

    /** Whether this accepts every payment of kind {@code purpose}, whatever it pays for. */
    boolean acceptsEvery(Purpose purpose);

    /** Whether this accepts no payment of kind {@code purpose}, whatever it pays for. */
    boolean acceptsNone(Purpose purpose);

    /** {@code purpose}, with a payment that doesn't say what it pays for judged as a spell. */
    private static Purpose judged(Purpose purpose) {
        return purpose == Purpose.OTHER ? Purpose.SPELL : purpose;
    }

    /** Casting a spell matching {@code spell}, or any spell when it is {@code null}. */
    record Spells(CardPredicate spell) implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return judged(purpose) == Purpose.SPELL && spell == null;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /** Casting the paying player's commander. */
    record CommanderSpells() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /**
     * Activating an ability of kind {@code kind} (any kind when {@code null}) whose source is a permanent matching
     * {@code source} (any source when {@code null}).
     */
    record Abilities(ManaPaidFor.AbilityKind kind, PermanentPredicate source) implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return purpose == Purpose.ABILITY && kind == null && source == null;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose != Purpose.ABILITY;
        }
    }

    /** Taking a special action (CR 116.2). */
    record SpecialActions() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return purpose == Purpose.SPECIAL_ACTION;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose != Purpose.SPECIAL_ACTION;
        }
    }

    /** Paying a cost while a spell or ability resolves. */
    record ResolutionCosts() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return purpose == Purpose.RESOLUTION_COST;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose != Purpose.RESOLUTION_COST;
        }
    }

    /** Any payment one of {@code options} accepts. */
    record AnyOf(List<ManaPaymentPredicate> options) implements ManaPaymentPredicate {
        public AnyOf {
            options = List.copyOf(options);
        }

        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return options.stream().anyMatch(option -> option.acceptsEvery(purpose));
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return options.stream().allMatch(option -> option.acceptsNone(purpose));
        }
    }

    /** Any payment {@code negated} doesn't accept. */
    record Not(ManaPaymentPredicate negated) implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return negated.acceptsNone(purpose);
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return negated.acceptsEvery(purpose);
        }
    }
}
