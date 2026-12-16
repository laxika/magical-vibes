package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ClassLevelUpEffect;
import com.github.laxika.magicalvibes.model.effect.EquipEffect;

/**
 * What a mana payment pays for, as a restriction on the mana judges it (CR 106.6): a spell being cast, an
 * activated ability, a special action (CR 116.2), a cost paid while a spell or ability resolves, or a payment
 * whose caller doesn't say.
 */
public sealed interface ManaPaidFor {

    /** The kind of payment this is. */
    ManaSpendContext.Purpose purpose();

    /**
     * Casting {@code card}.
     *
     * @param card     the spell; for a spell cast face down, its face-down characteristics, the only ones a
     *                 restriction sees (CR 708.4)
     * @param faceDown whether the spell is cast face down
     * @param kicked   whether the spell is kicked (CR 702.33d)
     * @param xValue   the X announced for the spell ({@code 0} when its cost has no X or X isn't announced yet), which
     *                 its mana value counts while it is on the stack (CR 202.3e)
     */
    record Spell(Card card, boolean faceDown, boolean kicked, int xValue) implements ManaPaidFor {

        /** Casting {@code card} face up and unkicked, with no X announced. */
        public Spell(Card card) {
            this(card, false, false, 0);
        }

        /** Casting {@code card} face up, kicked or not, with no X announced. */
        public static Spell kicked(Card card, boolean kicked) {
            return new Spell(card, false, kicked, 0);
        }

        /** Casting {@code card} face up, kicked or not, with X announced as {@code xValue}. */
        public static Spell of(Card card, boolean kicked, int xValue) {
            return new Spell(card, false, kicked, xValue);
        }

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

    /**
     * Taking a special action (CR 116.2), such as turning a face-down permanent face up or unlocking a Room's door.
     *
     * @param kind       which special action it is
     * @param permanent  the permanent turned face up or the Room unlocked, otherwise {@code null}
     * @param faceUpCost the cost paid to turn {@code permanent} face up, otherwise {@code null}
     */
    record SpecialAction(SpecialActionKind kind, Permanent permanent, FaceUpCost faceUpCost) implements ManaPaidFor {
        /** A special action not listed in {@link SpecialActionKind}. */
        public SpecialAction() {
            this(SpecialActionKind.OTHER, null, null);
        }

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

    /** Turning the face-down {@code permanent} face up by paying {@code cost} (CR 116.2b). */
    static SpecialAction turnFaceUp(Permanent permanent, FaceUpCost cost) {
        return new SpecialAction(SpecialActionKind.TURN_FACE_UP, permanent, cost);
    }

    /** Paying the unlock cost of one of {@code room}'s locked doors (CR 709.5e). */
    static SpecialAction unlockDoor(Permanent room) {
        return new SpecialAction(SpecialActionKind.UNLOCK_DOOR, room, null);
    }

    /** Activating {@code permanent}'s ability, a power-up ability when {@code powerUp}. */
    static ManaPaidFor ability(Permanent permanent, boolean powerUp) {
        return ability(permanent, powerUp ? AbilityKind.POWER_UP : AbilityKind.ACTIVATED);
    }

    /**
     * Activating {@code ability} of {@code permanent}: a class level bar's (CR 717.2c), a power-up ability, an equip
     * ability (CR 702.6a) or any other.
     */
    static ManaPaidFor ability(Permanent permanent, ActivatedAbility ability) {
        return ability(permanent, ability.getEffects().stream().anyMatch(ClassLevelUpEffect.class::isInstance)
                ? AbilityKind.CLASS_LEVEL
                : ability.isPowerUpAbility() ? AbilityKind.POWER_UP
                : ability.getEffects().stream().anyMatch(EquipEffect.class::isInstance) ? AbilityKind.EQUIP
                : AbilityKind.ACTIVATED);
    }

    /** Activating {@code permanent}'s ability of kind {@code kind}. */
    static ManaPaidFor ability(Permanent permanent, AbilityKind kind) {
        return new Ability(permanent.getCard(), permanent, kind);
    }

    /** What kind of activated ability a payment is for. */
    enum AbilityKind {
        /** Any activated ability not listed below. */
        ACTIVATED,
        /** A power-up ability (CR 702.193). */
        POWER_UP,
        /** The activated ability of a class level bar, which gains a Class a level (CR 717.2c). */
        CLASS_LEVEL,
        /** An equip ability (CR 702.6a). */
        EQUIP
    }

    /** Which special action a payment is for. */
    enum SpecialActionKind {
        /** Any special action not listed below. */
        OTHER,
        /** Turning a face-down permanent face up (CR 116.2b). */
        TURN_FACE_UP,
        /** Unlocking a Room's door (CR 709.5e). */
        UNLOCK_DOOR
    }

    /** The cost paid to turn a face-down permanent face up. */
    enum FaceUpCost {
        /** A morph or megamorph cost (CR 702.37e). */
        MORPH,
        /** A disguise cost (CR 702.168d). */
        DISGUISE,
        /** The mana cost of a manifested creature card (CR 701.40b). */
        MANIFESTED_MANA_COST,
        /** The mana cost of a cloaked creature card (CR 701.58b). */
        CLOAKED_MANA_COST
    }
}
