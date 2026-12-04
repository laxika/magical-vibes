package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import java.util.Objects;

/**
 * "Each opponent chooses money, friends, or secrets", "each opponent chooses fame or fortune", "each player creates
 * their choice of [a token] or [a token]": each player {@code choosers} names chooses one of {@code options}, words with
 * no rules meaning of their own, in APNAP order (CR 101.4), or in turn order starting with you
 * ({@link #startingWithYou()}, The Pit's ruling), each knowing the choices made before theirs. Nothing happens while
 * they choose; the steps after it act on the answers, "for each player who chose [option]" over
 * {@link Subjects#playersWhoChose(String)} ({@code PlayerCount} of it for "for each", the subject itself for "that
 * player"). Not a vote (CR 701.38a): no vote triggers or additional votes see it.
 *
 * <p>"Choose a kind of counter on a creature you control", "choose a counter on a permanent you control" is
 * {@link #counterKindOn}: the controller chooses one of the kinds of counter on the permanents {@code counterKindsOn}
 * names, the options found as the step resolves and named by {@code CounterType.choiceLabel()}; "a counter of that kind"
 * is {@code CounterType.CHOSEN} ({@code StackEntry.chosenCounterKind()}).
 *
 * <p>A {@link com.github.laxika.magicalvibes.model.StepKind#CHOOSE_OPTION} step that pauses at its end: it records who
 * chose which option ({@code StepOutcome.choices()}) as the last choice is made.
 *
 * @param choosers       who chooses one each; never a declared target
 * @param options        the options, in the order they are offered; empty for a choice of a kind of counter
 * @param first          who chooses first: {@code ACTIVE_PLAYER} for APNAP order, {@code YOU} for turn order from the
 *                       controller
 * @param counterKindsOn the permanents whose kinds of counter are the options; {@code null} for fixed options
 */
public record ChooseOptionEffect(PlayerSubject choosers, List<String> options,
                                 ChoosePermanentsEffect.FirstChooser first, PermanentSubject counterKindsOn)
        implements CardEffect {

    public ChooseOptionEffect {
        Objects.requireNonNull(choosers, "choosers");
        Objects.requireNonNull(first, "first");
        options = List.copyOf(options);
        if (choosers.declaresTarget()) {
            throw new IllegalArgumentException("Who chooses is no target of this step: " + choosers);
        }
        if (counterKindsOn != null) {
            if (!options.isEmpty() || counterKindsOn.declaresTarget()) {
                throw new IllegalArgumentException("A kind of counter is chosen among the counters on permanents "
                        + "named without a target: " + counterKindsOn + " " + options);
            }
        } else if (options.size() < 2 || options.stream().distinct().count() != options.size()) {
            throw new IllegalArgumentException("A choice is among two or more different options: " + options);
        }
        if (first == ChoosePermanentsEffect.FirstChooser.NEXT_OPPONENT) {
            throw new IllegalArgumentException("An option choice starts with the active player or with you");
        }
    }

    /** A choice among fixed options. */
    public ChooseOptionEffect(PlayerSubject choosers, List<String> options, ChoosePermanentsEffect.FirstChooser first) {
        this(choosers, options, first, null);
    }

    /** "Each [choosers] chooses [options]": one choice each, in APNAP order. */
    public static ChooseOptionEffect each(PlayerSubject choosers, String... options) {
        return new ChooseOptionEffect(choosers, List.of(options), ChoosePermanentsEffect.FirstChooser.ACTIVE_PLAYER);
    }

    /**
     * "Choose a kind of counter on [permanents]", "choose a counter on a permanent you control": the controller's choice
     * among the kinds of counter on the permanents {@code permanents} names that can be chosen, found as the step
     * resolves; a lone kind is taken unasked and none leaves nothing chosen.
     */
    public static ChooseOptionEffect counterKindOn(PermanentSubject permanents) {
        return new ChooseOptionEffect(Subjects.you(), List.of(), ChoosePermanentsEffect.FirstChooser.ACTIVE_PLAYER,
                Objects.requireNonNull(permanents, "permanents"));
    }

    /** This choice made in turn order starting with you ("starting with you and proceeding in turn order"). */
    public ChooseOptionEffect startingWithYou() {
        return new ChooseOptionEffect(choosers, options, ChoosePermanentsEffect.FirstChooser.YOU, counterKindsOn);
    }
}
