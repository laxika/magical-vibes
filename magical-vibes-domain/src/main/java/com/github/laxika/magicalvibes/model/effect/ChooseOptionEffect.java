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
 * <p>A {@link com.github.laxika.magicalvibes.model.StepKind#CHOOSE_OPTION} step that pauses at its end: it records who
 * chose which option ({@code StepOutcome.choices()}) as the last choice is made.
 *
 * @param choosers who chooses one each; never a declared target
 * @param options  the options, in the order they are offered
 * @param first    who chooses first: {@code ACTIVE_PLAYER} for APNAP order, {@code YOU} for turn order from the
 *                 controller
 */
public record ChooseOptionEffect(PlayerSubject choosers, List<String> options,
                                 ChoosePermanentsEffect.FirstChooser first) implements CardEffect {

    public ChooseOptionEffect {
        Objects.requireNonNull(choosers, "choosers");
        Objects.requireNonNull(first, "first");
        options = List.copyOf(options);
        if (choosers.declaresTarget()) {
            throw new IllegalArgumentException("Who chooses is no target of this step: " + choosers);
        }
        if (options.size() < 2 || options.stream().distinct().count() != options.size()) {
            throw new IllegalArgumentException("A choice is among two or more different options: " + options);
        }
        if (first == ChoosePermanentsEffect.FirstChooser.NEXT_OPPONENT) {
            throw new IllegalArgumentException("An option choice starts with the active player or with you");
        }
    }

    /** "Each [choosers] chooses [options]": one choice each, in APNAP order. */
    public static ChooseOptionEffect each(PlayerSubject choosers, String... options) {
        return new ChooseOptionEffect(choosers, List.of(options), ChoosePermanentsEffect.FirstChooser.ACTIVE_PLAYER);
    }

    /** This choice made in turn order starting with you ("starting with you and proceeding in turn order"). */
    public ChooseOptionEffect startingWithYou() {
        return new ChooseOptionEffect(choosers, options, ChoosePermanentsEffect.FirstChooser.YOU);
    }
}
