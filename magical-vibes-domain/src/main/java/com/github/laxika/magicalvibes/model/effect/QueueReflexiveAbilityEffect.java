package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

import java.util.Objects;

/**
 * Puts {@code effect} onto the stack as a reflexive triggered ability.
 *
 * <p>This is used as a resolution continuation after an asynchronous action such as surveil has
 * completed. The wrapped effect is not targeted until its own triggered ability resolves.</p>
 *
 * <p>The reflexive ability records what the resolving ability was about: its X, its trigger event and the value the
 * preceding action recorded as the event value. An effect that means "that much" or "that many" reads the event value
 * ({@code EventValue}, an event-value predicate); X is the resolving ability's own X.</p>
 *
 * <p>The reflexive ability's targets are its effect's own, or, for several target groups ("up to one target creature you
 * control fights target creature an opponent controls", Earth Rumble), the card's {@code target(...)} groups bound to
 * {@code effect} with {@code bindEffect}, which it chooses group by group as it goes on the stack (CR 603.3d). Bound to
 * the reflexive effect and not to the effect carrying it, they are no target of the spell that makes it.</p>
 *
 * @param effect the effect of the reflexive triggered ability
 * @param useEntryTargetAsTriggeringPermanent whether the resolving entry's target is "that creature" of the
 *                                            reflexive ability
 * @param aboutPickedPermanent whether the reflexive ability is about a permanent an earlier step of the resolution
 *                             picked ("when a creature is put onto the battlefield this way, it deals damage ...",
 *                             "create a token. When you do, ... that token"): the first of the resolving entry's picks
 *                             ({@code StackEntry.recordPicks}) is taken off them and is the source permanent of the
 *                             reflexive ability instead of the permanent whose ability queued it, so one such step
 *                             per picked permanent puts one ability on the stack for each, in order. With no pick
 *                             left the ability is not put on the stack
 * @param eventValue           "that much", "where X is the number of creatures tapped this way": the reflexive
 *                             ability's event value, evaluated against the resolving entry as the ability is made
 *                             (an {@code AmountThisWay} reads the steps before it, CR 608.2h), so its target
 *                             restriction and its effect read it as the event value; {@code null} keeps the resolving
 *                             entry's
 * @param declaredTarget       "you may pay ... equal to target permanent's mana value. When you do, destroy that
 *                             permanent": the target the ability carrying this step declares as it goes on the stack
 *                             (CR 603.3d), the reflexive ability being about it with no target of its own (its
 *                             "that creature"), or {@code null} when the card-level target belongs to the reflexive
 *                             ability
 * @param actingPermanent      "when one or more Equipment become attached to that creature this way, that creature
 *                             deals damage equal to its power ...": the permanent an earlier step of the resolution
 *                             named ({@code Subjects.target(0)}, {@code Subjects.thisWay(kind)}), found as the ability
 *                             is made, which is the reflexive ability's source permanent, so it is the object that
 *                             deals the damage and whose power is read, as it is or last existed (CR 608.2h); with
 *                             none found the ability is not put on the stack. {@code null} keeps the resolving entry's
 *                             source
 * @param thatPlayer           "choose a player at random. When you do, ... another target creature that player
 *                             controls": the player an earlier step of the resolution named
 *                             ({@code Subjects.playersThisWay(StepKind.CHOOSE)}), found as the ability is made and
 *                             recorded as its triggering player, which its target restriction reads
 *                             ({@code PermanentControlledByTriggeringPlayerPredicate}) as the ability goes on the stack
 *                             (CR 603.3d); {@code null} keeps the resolving entry's
 * @param eachAbout            "tap up to one untapped creature you control for each opponent. When you do, ... that
 *                             player ... the tapped creature's power": one reflexive ability for each permanent this
 *                             names ({@code Subjects.thisWay(StepKind.TAP)}), in order, each about its own permanent
 *                             (its triggering permanent, read as it is or last existed) and, when the resolution's
 *                             CHOOSE step chose that permanent for a player
 *                             ({@link com.github.laxika.magicalvibes.model.StepOutcome.Choice#forId()}), that player
 *                             (its triggering player), which its target restriction reads as it goes on the stack
 *                             (CR 603.3d); with none named no ability is made. {@code null} makes one ability
 * @param whenEnters           "return target permanent card ... When that permanent enters, ...": the ability is an
 *                             enters trigger about the permanents this names ({@code Subjects.returnedThisResolution()}),
 *                             which entered earlier in the resolution that makes it. It triggers only on an entry that
 *                             causes abilities to trigger, each permanent judged as it exists on the battlefield: none
 *                             named, or every one's entering stopped from causing triggers (Torpor Orb, Hushbringer,
 *                             Doorkeeper Thrull, their rulings; Elesh Norn, Mother of Machines when the ability is a
 *                             permanent's that an opponent of hers controls) makes no ability. Its source stays the
 *                             resolving entry's: a spell's (CR 603.7d). With {@code aboutPickedPermanent} ("when an
 *                             Equipment enters this way, attach it ...") the picked permanent is judged alone and is
 *                             the ability's source permanent. {@code null} is no such condition
 */
public record QueueReflexiveAbilityEffect(CardEffect effect, boolean useEntryTargetAsTriggeringPermanent,
                                           boolean aboutPickedPermanent, DynamicAmount eventValue,
                                           TargetSpec declaredTarget, PermanentSubject actingPermanent,
                                           PlayerSubject thatPlayer, PermanentSubject eachAbout,
                                           PermanentSubject whenEnters)
        implements CardEffect {

    public QueueReflexiveAbilityEffect(CardEffect effect, boolean useEntryTargetAsTriggeringPermanent,
                                       boolean aboutPickedPermanent, DynamicAmount eventValue,
                                       TargetSpec declaredTarget, PermanentSubject actingPermanent,
                                       PlayerSubject thatPlayer) {
        this(effect, useEntryTargetAsTriggeringPermanent, aboutPickedPermanent, eventValue, declaredTarget,
                actingPermanent, thatPlayer, null, null);
    }

    public QueueReflexiveAbilityEffect(CardEffect effect) {
        this(effect, false, false);
    }

    public QueueReflexiveAbilityEffect(CardEffect effect, boolean useEntryTargetAsTriggeringPermanent,
                                       boolean aboutPickedPermanent, DynamicAmount eventValue,
                                       TargetSpec declaredTarget) {
        this(effect, useEntryTargetAsTriggeringPermanent, aboutPickedPermanent, eventValue, declaredTarget, null,
                null);
    }

    public QueueReflexiveAbilityEffect(CardEffect effect, boolean useEntryTargetAsTriggeringPermanent,
                                       boolean aboutPickedPermanent, DynamicAmount eventValue) {
        this(effect, useEntryTargetAsTriggeringPermanent, aboutPickedPermanent, eventValue, null);
    }

    public QueueReflexiveAbilityEffect(CardEffect effect, boolean useEntryTargetAsTriggeringPermanent,
                                       boolean aboutPickedPermanent) {
        this(effect, useEntryTargetAsTriggeringPermanent, aboutPickedPermanent, null);
    }

    /**
     * The reflexive ability of {@code effect} whose "that much" is {@code amount} ("tap any number of untapped
     * artifacts you control. When you do, this Saga deals that much damage ...", Yotia Declares War).
     */
    public static QueueReflexiveAbilityEffect withEventValue(CardEffect effect, DynamicAmount amount) {
        return new QueueReflexiveAbilityEffect(effect, false, false, Objects.requireNonNull(amount, "amount"));
    }

    /**
     * The reflexive ability of {@code effect}, whose target is "up to one target" when {@code upToOneTarget} (its
     * controller may choose none).
     */
    public static QueueReflexiveAbilityEffect of(CardEffect effect, boolean upToOneTarget) {
        return new QueueReflexiveAbilityEffect(upToOneTarget ? SequenceEffect.upToOneTarget(effect) : effect);
    }

    /** The reflexive ability whose "that creature" is the resolving entry's target. */
    public static QueueReflexiveAbilityEffect aboutEntryTarget(CardEffect effect) {
        return new QueueReflexiveAbilityEffect(effect, true, false);
    }

    /**
     * The reflexive ability about the target its carrying ability declares ({@code declaredTarget}, chosen as that
     * ability goes on the stack): it has no target, and "that permanent" is the carrying ability's target, which its
     * effect names as {@code Subjects.triggering()} (Behemoth of Vault 0: "you may pay an amount of {E} equal to target
     * nonland permanent's mana value. When you do, destroy that permanent", its rulings).
     */
    public static QueueReflexiveAbilityEffect aboutDeclaredTarget(CardEffect effect, TargetSpec declaredTarget) {
        return new QueueReflexiveAbilityEffect(effect, true, false, null,
                Objects.requireNonNull(declaredTarget, "declaredTarget"));
    }

    /** The reflexive ability about the next permanent an earlier step of the resolution picked. */
    public static QueueReflexiveAbilityEffect aboutPickedPermanent(CardEffect effect) {
        return new QueueReflexiveAbilityEffect(effect, false, true);
    }

    /**
     * "When an Equipment enters this way, attach it to target creature you control", "when a creature is put onto the
     * battlefield this way, it deals damage ...": {@link #aboutPickedPermanent} whose trigger event is that permanent
     * entering, so a permanent whose entering doesn't cause abilities to trigger ({@link #whenEnters()}) makes no ability
     * (Adaptive Armorer under Doorkeeper Thrull). For a picked permanent an earlier step put onto the battlefield, never
     * one a player chose among those already there.
     */
    public static QueueReflexiveAbilityEffect whenPickedPermanentEnters(CardEffect effect) {
        return new QueueReflexiveAbilityEffect(effect, false, true, null, null, null, null, null, Subjects.picked());
    }

    /**
     * The reflexive ability whose source permanent is the one {@code permanent} names in the resolution that makes it
     * ("that creature deals damage equal to its power to up to one target creature", Thorin, Mountain-king): the
     * permanent "does" the effect (CR 608.2h).
     */
    public static QueueReflexiveAbilityEffect actedBy(CardEffect effect, PermanentSubject permanent) {
        return new QueueReflexiveAbilityEffect(effect, false, false, null, null,
                Objects.requireNonNull(permanent, "permanent"), null);
    }

    /**
     * The reflexive ability whose "that player" is the one {@code player} names in the resolution that makes it
     * ("choose a player at random. When you do, this creature fights another target creature that player controls",
     * Strax, Sontaran Nurse): its target restriction and its effect read it as the ability's triggering player.
     */
    public static QueueReflexiveAbilityEffect aboutPlayer(CardEffect effect, PlayerSubject player) {
        return new QueueReflexiveAbilityEffect(effect, false, false, null, null, null,
                Objects.requireNonNull(player, "player"));
    }

    /**
     * One reflexive ability for each permanent {@code permanents} names ("for each opponent, tap up to one untapped
     * creature you control. When you do, gain control of target creature that player controls with power less than or
     * equal to the tapped creature's power", Nihiloor, whose rulings make one ability per creature tapped): each about
     * its own permanent and the player the resolution's CHOOSE step chose it for.
     */
    public static QueueReflexiveAbilityEffect eachAbout(CardEffect effect, PermanentSubject permanents) {
        return new QueueReflexiveAbilityEffect(effect, false, false, null, null, null, null,
                Objects.requireNonNull(permanents, "permanents"), null);
    }

    /**
     * The enters trigger a resolution makes about the permanents {@code permanents} names, which entered earlier in it
     * ("return target permanent card in an opponent's graveyard to the battlefield under their control. When that
     * permanent enters, return up to one target permanent card with equal or lesser mana value from your graveyard",
     * Jailbreak): made only when their entering causes abilities to trigger ({@link #whenEnters()}), with
     * {@code eventValue}, if not {@code null}, as its event value ("equal or lesser mana value":
     * {@code AmountThisWay.returnedManaValue()}).
     */
    public static QueueReflexiveAbilityEffect whenEnters(CardEffect effect, PermanentSubject permanents,
                                                         DynamicAmount eventValue) {
        return new QueueReflexiveAbilityEffect(effect, false, false, eventValue, null, null, null, null,
                Objects.requireNonNull(permanents, "permanents"));
    }

    public QueueReflexiveAbilityEffect {
        Objects.requireNonNull(effect, "effect");
        if (actingPermanent != null && aboutPickedPermanent) {
            throw new IllegalArgumentException("A reflexive ability has one source permanent: " + actingPermanent);
        }
        if (eachAbout != null && (useEntryTargetAsTriggeringPermanent || aboutPickedPermanent
                || declaredTarget != null || thatPlayer != null || eachAbout.declaresTarget())) {
            throw new IllegalArgumentException("One ability for each of several permanents is about that permanent: "
                    + eachAbout);
        }
        if (whenEnters != null && (eachAbout != null || actingPermanent != null)) {
            throw new IllegalArgumentException("An enters trigger a resolution makes keeps the resolving entry's"
                    + " source: " + whenEnters);
        }
    }

    @Override
    public TargetSpec targetSpec() {
        return declaredTarget == null ? TargetSpec.NONE : declaredTarget;
    }

    @Override
    public boolean targetsChosenByReflexiveAbility() {
        return declaredTarget == null;
    }
}
