package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ClassLevelUpEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;

/**
 * What a mana payment pays for, as a restriction on the mana judges it (CR 106.6): a spell being cast, an
 * activated ability, a special action (CR 116.2), a cost paid while a spell or ability resolves, or a cost to attack
 * or block.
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
     * @param cast     where the spell is cast from and how; {@link CastFacts#HAND} when {@code null}
     */
    record Spell(Card card, boolean faceDown, boolean kicked, int xValue, CastFacts cast) implements ManaPaidFor {

        public Spell {
            cast = cast == null ? CastFacts.HAND : cast;
        }

        /** Casting {@code card} from hand in the ordinary way. */
        public Spell(Card card, boolean faceDown, boolean kicked, int xValue) {
            this(card, faceDown, kicked, xValue, CastFacts.HAND);
        }

        /** Casting {@code card} face up and unkicked from hand, with no X announced. */
        public Spell(Card card) {
            this(card, false, false, 0);
        }

        /** This spell, cast as {@code newCast} says. */
        public Spell withCast(CastFacts newCast) {
            return new Spell(card, faceDown, kicked, xValue, newCast);
        }

        /**
         * Casting {@code card} face up with no X announced. {@code kicked} says whether it pays its optional cost, which
         * kicks it only when that cost is a kicker cost (CR 702.33d), not bargain or offspring.
         */
        public static Spell kicked(Card card, boolean kicked) {
            return of(card, kicked, 0);
        }

        /** {@link #kicked(Card, boolean)} with X announced as {@code xValue}. */
        public static Spell of(Card card, boolean kicked, int xValue) {
            return new Spell(card, false, kicked && KickerEffect.kicksWhenPaid(card), xValue);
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
     * @param ability         the ability activated, or {@code null} when the payment doesn't say which
     */
    record Ability(Card source, Permanent sourcePermanent, AbilityKind kind, ActivatedAbility ability)
            implements ManaPaidFor {

        /** Activating an ability of {@code kind} of {@code source} that the payment doesn't name. */
        public Ability(Card source, Permanent sourcePermanent, AbilityKind kind) {
            this(source, sourcePermanent, kind, null);
        }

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

    /**
     * Where a spell is cast from and how (CR 601.2a).
     *
     * @param zone   the zone the card is cast from
     * @param method the permission it is cast with, when it matters to restricted mana
     */
    record CastFacts(Zone zone, CastMethod method) {

        /** Cast from hand in the ordinary way. */
        public static final CastFacts HAND = new CastFacts(Zone.HAND, CastMethod.NORMAL);

        public CastFacts {
            zone = zone == null ? Zone.HAND : zone;
            method = method == null ? CastMethod.NORMAL : method;
        }

        /** Cast from {@code zone} ({@link Zone#HAND} when {@code null}) in the ordinary way. */
        public static CastFacts from(Zone zone) {
            return new CastFacts(zone, CastMethod.NORMAL);
        }
    }

    /** The permission a spell is cast with, when restricted mana asks about it. */
    enum CastMethod {
        /** Any way not listed below. */
        NORMAL,
        /** With flashback, paying its flashback cost (CR 702.34a). */
        FLASHBACK,
        /** With disturb, paying its disturb cost (CR 702.146a). */
        DISTURB
    }

    /** A cost paid while a spell or ability resolves, such as Mana Leak's or an echo cost. */
    record ResolutionCost() implements ManaPaidFor {
        @Override
        public ManaSpendContext.Purpose purpose() {
            return ManaSpendContext.Purpose.RESOLUTION_COST;
        }
    }

    /**
     * A cost to attack or to block (CR 508.1h, 509.1d), such as Propaganda's or Ghostly Prison's: neither a spell nor
     * an ability.
     */
    record CombatCost() implements ManaPaidFor {
        @Override
        public ManaSpendContext.Purpose purpose() {
            return ManaSpendContext.Purpose.COMBAT_COST;
        }
    }

    /** Turning the face-down {@code permanent} face up by paying {@code cost} (CR 116.2b). */
    static SpecialAction turnFaceUp(Permanent permanent, FaceUpCost cost) {
        return new SpecialAction(SpecialActionKind.TURN_FACE_UP, permanent, cost);
    }

    /** Foretelling a card from hand (CR 116.2h). */
    static SpecialAction foretell() {
        return new SpecialAction(SpecialActionKind.FORETELL, null, null);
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
        return new Ability(permanent.getCard(), permanent,
                ability.getEffects().stream().anyMatch(ClassLevelUpEffect.class::isInstance)
                        ? AbilityKind.CLASS_LEVEL
                        : ability.isPowerUpAbility() ? AbilityKind.POWER_UP
                        : ability.isEquipAbility() ? AbilityKind.EQUIP
                        : AbilityKind.ACTIVATED, ability);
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
        UNLOCK_DOOR,
        /** Foretelling a card from hand (CR 116.2h). */
        FORETELL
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
