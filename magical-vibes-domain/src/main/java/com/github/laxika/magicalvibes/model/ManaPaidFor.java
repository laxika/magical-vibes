package com.github.laxika.magicalvibes.model;

/**
 * What a mana payment pays for, as a restriction on the mana judges it (CR 106.6): a spell being cast, an
 * activated ability, a special action (CR 116.2), a cost paid while a spell or ability resolves, or a payment
 * whose caller doesn't say.
 */
public sealed interface ManaPaidFor {

    /** The kind of payment this is. */
    ManaSpendContext.Purpose purpose();

    /** Casting {@code card}. */
    record Spell(Card card) implements ManaPaidFor {
        @Override
        public ManaSpendContext.Purpose purpose() {
            return ManaSpendContext.Purpose.SPELL;
        }
    }

    /**
     * Activating an ability of {@code source}.
     *
     * @param source          the ability's source card, or {@code null} when it has none
     * @param sourcePermanent the source when it is a permanent on the battlefield, otherwise {@code null}
     * @param kind            what kind of activated ability it is
     */
    record Ability(Card source, Permanent sourcePermanent, AbilityKind kind) implements ManaPaidFor {
        @Override
        public ManaSpendContext.Purpose purpose() {
            return ManaSpendContext.Purpose.ABILITY;
        }
    }

    /** Taking a special action (CR 116.2), such as unlocking a Room or rolling the planar die. */
    record SpecialAction() implements ManaPaidFor {
        @Override
        public ManaSpendContext.Purpose purpose() {
            return ManaSpendContext.Purpose.SPECIAL_ACTION;
        }
    }

    /** A cost paid while a spell or ability resolves, such as Mana Leak's or an echo cost. */
    record ResolutionCost() implements ManaPaidFor {
        @Override
        public ManaSpendContext.Purpose purpose() {
            return ManaSpendContext.Purpose.RESOLUTION_COST;
        }
    }

    /** A payment whose caller doesn't say what it pays for. */
    record Other() implements ManaPaidFor {
        @Override
        public ManaSpendContext.Purpose purpose() {
            return ManaSpendContext.Purpose.OTHER;
        }
    }

    /** Activating {@code permanent}'s ability, a power-up ability when {@code powerUp}. */
    static ManaPaidFor ability(Permanent permanent, boolean powerUp) {
        return new Ability(permanent.getCard(), permanent, powerUp ? AbilityKind.POWER_UP : AbilityKind.ACTIVATED);
    }

    /** What kind of activated ability a payment is for. */
    enum AbilityKind {
        /** Any activated ability not listed below. */
        ACTIVATED,
        /** A power-up ability (CR 702.193). */
        POWER_UP
    }
}
