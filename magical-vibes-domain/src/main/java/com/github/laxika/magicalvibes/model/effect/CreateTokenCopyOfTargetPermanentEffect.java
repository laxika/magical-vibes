package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.TokenInstructions;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Creates a token that's a copy of a permanent, named by {@link #subject()}:
 * <ul>
 *   <li>{@code target()} (the default): the permanent the stack entry targets (or references by its targetId);</li>
 *   <li>{@code triggering()} ({@link #ofTriggeringPermanent()}): the permanent the trigger event was about ("a copy of
 *       that creature"); with several ("one or more … enter"), one of them chosen as the ability resolves ("a copy of
 *       one of them");</li>
 *   <li>{@code triggeringAll()} ({@link #ofEachTriggeringPermanent()}): each permanent the trigger event was about ("for
 *       each of them, create a token that's a copy of it");</li>
 *   <li>{@code attached()} ({@link #ofAttached()}): what the source Aura or Equipment is attached to ("a copy of
 *       enchanted creature", "equipped creature"), read as the ability resolves, else as the source last existed;</li>
 *   <li>{@code named(id)} ({@link #ofNamed}): one given permanent (the creature a token-creation replacement copies
 *       instead);</li>
 *   <li>{@code source()} ({@link #sourceCopy()}): the effect's own source ("create a token that's a copy of this
 *       creature", embalm, eternalize, offspring): the permanent while it is on the battlefield, else as it last
 *       existed there (CR 608.2h, 113.7a), else the source card itself (a graveyard ability, a "when you cast"
 *       trigger).</li>
 *   <li>{@code departedThisWay(kind)}: "for each artifact destroyed this way, create a token that's a copy of it" (Red
 *       Sun's Twilight), each copied as it last existed on the battlefield.</li>
 * </ul>
 * Only {@code target()} targets. A non-target permanent that has left the battlefield is copied as it last existed
 * there (CR 608.2h, 111.12). The token copies all copiable characteristics per CR 707.2.
 *
 * <p>The effect's controller creates the tokens, unless {@code tokenController} names other players
 * ({@link #forController(PlayerSubject)}: "each player except that creature's controller creates a token that's a copy
 * of it", "each opponent who accepted creates one", "target opponent creates a token that's a copy of it"): each of
 * them creates the copies, owns them and controls them (CR 111.2), in the order the subject names them;
 * {@code itsChooser()} over {@code thisWay(CHOOSE)} has each permanent copied by the player who chose it ("each player
 * creates a token that's a copy of the creature they chose"), and over {@code nthChosenByEach(n)} each player's
 * {@code n}th choice ("a copy of the first creature they chose"). {@code null} is the effect's controller.
 *
 * <p>A copy of a permanent is a plain one unless more is chained to it: {@code ofTarget().except(CopyExceptions
 * .withKeywords(Keyword.HASTE).alsoNotLegendary()).tapped()}. What is part of the copy ("except it has haste") goes into
 * {@code exceptions}, what the effect does with the token it created ("that token gains haste") into
 * {@code instructions}.
 *
 * @param subject              the permanents copied
 * @param amount               how many copies of each are created
 * @param exceptions           what the copy has instead of or beside the copied values (CR 707.9)
 * @param instructions         how the tokens enter, what they gain and what happens to them later
 * @param tokenController      who creates the tokens; {@code null} for the effect's controller
 * @param animateIfNotCreature what each token that isn't a creature becomes once it has entered; {@code null} for none
 * @param linkedToSource       whether the source remembers the tokens as created with it ("exile all tokens created with
 *                             this creature")
 */
public record CreateTokenCopyOfTargetPermanentEffect(
        PermanentSubject subject,
        DynamicAmount amount,
        CopyExceptions exceptions,
        TokenInstructions instructions,
        PlayerSubject tokenController,
        AnimatePermanentsEffect animateIfNotCreature,
        boolean linkedToSource
) implements CardEffect {

    public CreateTokenCopyOfTargetPermanentEffect {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(exceptions, "exceptions");
        exceptions.requireNothingKept();
        Objects.requireNonNull(instructions, "instructions");
        if (tokenController instanceof PlayerSubject.You) {
            tokenController = null;
        }
        if (tokenController instanceof PlayerSubject.ItsChooser && !(subject instanceof PermanentSubject.ThisWay)
                && !(subject instanceof PermanentSubject.NthChosenByEach)) {
            throw new IllegalArgumentException("Each chooser copies what they chose this way: " + subject);
        }
        if (tokenController != null && instructions.attacking()) {
            throw new IllegalArgumentException("Tokens other players create don't enter attacking");
        }
        if (!(subject instanceof PermanentSubject.Target && ((PermanentSubject.Target) subject).group() == null)
                && !(subject instanceof PermanentSubject.Source)
                && !(subject instanceof PermanentSubject.Triggering)
                && !(subject instanceof PermanentSubject.TriggeringAll)
                && !(subject instanceof PermanentSubject.Attached)
                && !(subject instanceof PermanentSubject.Named)
                && !(subject instanceof PermanentSubject.ThisWay)
                && !(subject instanceof PermanentSubject.NthChosenByEach)
                && !(subject instanceof PermanentSubject.DepartedThisWay)
                && !(subject instanceof PermanentSubject.ControlledBy)
                && !(subject instanceof PermanentSubject.Returned)
                && !(subject instanceof PermanentSubject.Except)) {
            throw new IllegalArgumentException("A token copy copies target(), source(), triggering(), triggeringAll(), "
                    + "attached(), named(id), thisWay(kind), nthChosenByEach(n), departedThisWay(kind), "
                    + "controlledBy(players, filter), returned() or except(...): " + subject);
        }
        if (animateIfNotCreature != null
                && (!(animateIfNotCreature.power() instanceof Fixed)
                || !(animateIfNotCreature.toughness() instanceof Fixed)
                || !(animateIfNotCreature.subject() instanceof PermanentSubject.Target)
                || !Duration.PERMANENT.equals(animateIfNotCreature.duration()))) {
            throw new IllegalArgumentException(
                    "Post-entry animation must be a permanent TARGET animation with fixed power and toughness");
        }
    }

    /** "Create a token that's a copy of [subject]": one plain copy of each permanent {@code subject} names. */
    public static CreateTokenCopyOfTargetPermanentEffect of(PermanentSubject subject) {
        return new CreateTokenCopyOfTargetPermanentEffect(subject, new Fixed(1), CopyExceptions.NONE,
                TokenInstructions.NONE, null, null, false);
    }

    /** "Create a token that's a copy of target creature", and the options of a copy whose subject another effect names. */
    public static CreateTokenCopyOfTargetPermanentEffect ofTarget() {
        return of(Subjects.target());
    }

    /**
     * "Create a token that's a copy of that creature": the permanent the trigger event was about; with several
     * ("whenever one or more … enter"), one of them chosen as the ability resolves.
     */
    public static CreateTokenCopyOfTargetPermanentEffect ofTriggeringPermanent() {
        return of(Subjects.triggering());
    }

    /** "For each of them, create a token that's a copy of it": each permanent the trigger event was about. */
    public static CreateTokenCopyOfTargetPermanentEffect ofEachTriggeringPermanent() {
        return of(Subjects.triggeringAll());
    }

    /**
     * "Create a token that's a copy of enchanted creature" ("equipped creature"): what the source Aura or Equipment is
     * attached to; with the source gone, what it was attached to as it last existed (CR 608.2h).
     */
    public static CreateTokenCopyOfTargetPermanentEffect ofAttached() {
        return of(Subjects.attached());
    }

    /** A copy of the permanent {@code permanentId} (as it last existed once it has left). */
    public static CreateTokenCopyOfTargetPermanentEffect ofNamed(UUID permanentId) {
        return of(Subjects.named(permanentId));
    }

    /**
     * "Create a token that's a copy of this creature", "a copy of it" of an embalm or eternalize ability: the source
     * permanent, as it last existed on the battlefield once it has left (CR 608.2h, 113.7a), else the source card.
     */
    public static CreateTokenCopyOfTargetPermanentEffect sourceCopy() {
        return of(Subjects.source());
    }

    /**
     * Offspring's "create a 1/1 token copy of it" (CR 702.175a): a copy of the effect's own source, except it's 1/1.
     */
    public static CreateTokenCopyOfTargetPermanentEffect offspringCopy() {
        return sourceCopy().except(CopyExceptions.withBasePowerToughness(1, 1));
    }

    /** This copy effect, copying what {@code newSubject} names. */
    public CreateTokenCopyOfTargetPermanentEffect withSubject(PermanentSubject newSubject) {
        return new CreateTokenCopyOfTargetPermanentEffect(newSubject, amount, exceptions, instructions, tokenController,
                animateIfNotCreature, linkedToSource);
    }

    /** This copy effect creating {@code count} copies of each permanent it copies. */
    public CreateTokenCopyOfTargetPermanentEffect withAmount(DynamicAmount count) {
        return new CreateTokenCopyOfTargetPermanentEffect(subject, count, exceptions, instructions, tokenController,
                animateIfNotCreature, linkedToSource);
    }

    /** This copy effect creating {@code count} copies of each permanent it copies. */
    public CreateTokenCopyOfTargetPermanentEffect withAmount(int count) {
        return withAmount(new Fixed(count));
    }

    /** This copy effect with {@code newExceptions} as its copy exceptions (CR 707.9). */
    public CreateTokenCopyOfTargetPermanentEffect except(CopyExceptions newExceptions) {
        return new CreateTokenCopyOfTargetPermanentEffect(subject, amount, newExceptions, instructions, tokenController,
                animateIfNotCreature, linkedToSource);
    }

    /** This copy effect with {@code newInstructions} for the tokens it creates. */
    public CreateTokenCopyOfTargetPermanentEffect withInstructions(TokenInstructions newInstructions) {
        return new CreateTokenCopyOfTargetPermanentEffect(subject, amount, exceptions, newInstructions, tokenController,
                animateIfNotCreature, linkedToSource);
    }

    /**
     * This copy effect with the tokens created by each player {@code players} names, in that order ("each player
     * except that creature's controller creates a token that's a copy of it", "its controller creates a token that's a
     * copy of it"); {@code you()} is the effect's controller.
     */
    public CreateTokenCopyOfTargetPermanentEffect forController(PlayerSubject players) {
        return new CreateTokenCopyOfTargetPermanentEffect(subject, amount, exceptions, instructions, players,
                animateIfNotCreature, linkedToSource);
    }

    /**
     * Returns this copy effect with a permanent animation applied to each created token that is not a
     * creature once it has entered, for "if the token isn't a creature, it becomes a 2/2 Robot Villain
     * creature in addition to its other types". Unlike a copy exception (CR 707.9b), the animation is
     * a separate effect applied after the token entered, so it is not part of the token's copiable
     * values and entry triggers see the plain copy. The animation must be a permanent {@code TARGET}
     * animation with fixed power and toughness.
     */
    public CreateTokenCopyOfTargetPermanentEffect withAnimationIfNotCreature(AnimatePermanentsEffect animation) {
        return new CreateTokenCopyOfTargetPermanentEffect(subject, amount, exceptions, instructions, tokenController,
                animation, linkedToSource);
    }

    /** This copy effect, its source remembering the tokens as created with it. */
    public CreateTokenCopyOfTargetPermanentEffect rememberedBySource() {
        return new CreateTokenCopyOfTargetPermanentEffect(subject, amount, exceptions, instructions, tokenController,
                animateIfNotCreature, true);
    }

    /** "The token enters tapped." */
    public CreateTokenCopyOfTargetPermanentEffect tapped() {
        return withInstructions(instructions.withTapped(true));
    }

    /** "The token enters tapped and attacking": its controller chooses what it attacks (CR 508.4). */
    public CreateTokenCopyOfTargetPermanentEffect tappedAndAttacking() {
        return withInstructions(instructions.withTapped(true).withAttacking(true));
    }

    /** "The token enters tapped and attacking [that player]" (CR 508.4). */
    public CreateTokenCopyOfTargetPermanentEffect tappedAndAttacking(PlayerSubject player) {
        return withInstructions(instructions.withTapped(true).attacking(player));
    }

    /**
     * This copy effect with each token entering with {@code count} {@code counterType} counters too, the number
     * measured as the effect resolves ("the token enters with half that many +1/+1 counters on it").
     */
    public CreateTokenCopyOfTargetPermanentEffect enteringWithCounters(CounterType counterType, DynamicAmount count) {
        Map<CounterType, DynamicAmount> counters = new EnumMap<>(CounterType.class);
        counters.putAll(instructions.counters());
        counters.put(counterType, count);
        return withInstructions(instructions.withCounters(counters));
    }

    /** "That token gains haste" for as long as it exists; "except it has haste" is an exception. */
    public CreateTokenCopyOfTargetPermanentEffect gainingHaste() {
        return withInstructions(instructions.gaining(Set.of(Keyword.HASTE), Duration.PERMANENT));
    }

    /** "That token gains haste until end of turn." */
    public CreateTokenCopyOfTargetPermanentEffect gainingHasteUntilEndOfTurn() {
        return withInstructions(instructions.gaining(Set.of(Keyword.HASTE), Duration.UNTIL_END_OF_TURN));
    }

    /** "That token gains [abilities]" for as long as it exists; "except it has [an ability]" is an exception. */
    public CreateTokenCopyOfTargetPermanentEffect gaining(Ability... abilities) {
        return withInstructions(instructions.gaining(abilities));
    }

    /** "Exile that token at the beginning of the next end step." */
    public CreateTokenCopyOfTargetPermanentEffect exiledAtNextEndStep() {
        return withInstructions(instructions.withLater(DelayedPermanentActionKind.EXILE_AT_END_STEP));
    }

    /** "Exile that token at end of combat." */
    public CreateTokenCopyOfTargetPermanentEffect exiledAtEndOfCombat() {
        return withInstructions(instructions.withLater(DelayedPermanentActionKind.EXILE_AT_END_OF_COMBAT));
    }

    /** "Sacrifice that token at the beginning of the next end step." */
    public CreateTokenCopyOfTargetPermanentEffect sacrificedAtNextEndStep() {
        return withInstructions(instructions.withLater(DelayedPermanentActionKind.SACRIFICE_AT_END_STEP));
    }

    /** "Sacrifice that token at the beginning of the next upkeep." */
    public CreateTokenCopyOfTargetPermanentEffect sacrificedAtNextUpkeep() {
        return withInstructions(instructions.withLater(DelayedPermanentActionKind.SACRIFICE_AT_NEXT_UPKEEP));
    }

    /**
     * What this copy effect does with its tokens, without what it copies: no copy exceptions, and for its own
     * controller. A "create ... instead" replacement (Esix, Fractal Bloom, Mirrormind Crown, Moonlit Meditation) creates
     * its substitutes with this, since the instructions still apply to the tokens created instead; the exceptions
     * (CR 707.9) describe the replaced copy, not the substitutes.
     */
    public CreateTokenCopyOfTargetPermanentEffect instructionsOnly() {
        return new CreateTokenCopyOfTargetPermanentEffect(Subjects.target(), new Fixed(1), CopyExceptions.NONE,
                instructions, null, animateIfNotCreature, linkedToSource);
    }

    /**
     * A copy of the effect's own source is made by its own ability (offspring's separate "when this creature enters"
     * trigger), so it still happens when a target of another effect sharing its stack entry has become illegal; one
     * whose creating player is a target is not.
     */
    @Override
    public boolean resolvesWhenTargetIllegal() {
        return subject instanceof PermanentSubject.Source
                && (tokenController == null || !tokenController.declaresTarget());
    }

    @Override
    public TargetSpec targetSpec() {
        if (subject instanceof PermanentSubject.Source && tokenController != null && tokenController.declaresTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        if (subject instanceof PermanentSubject.ControlledBy set && set.players().declaresTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        return subject.declaresTarget() ? TargetSpec.benign(TargetPredicates.permanent()) : TargetSpec.NONE;
    }
}
