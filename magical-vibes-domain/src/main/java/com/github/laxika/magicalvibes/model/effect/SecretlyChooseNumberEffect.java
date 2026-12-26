package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "[Each player | you and target opponent] secretly chooses a number. Then those numbers are revealed.": every player
 * {@code choosers} names is asked for one number, and no log line, prompt or view tells it to anyone before the last one
 * is chosen. "Each player hides at least one item, then all players reveal them simultaneously" is a number of 1 or more.
 *
 * <p>A {@link com.github.laxika.magicalvibes.model.StepKind#CHOOSE_NUMBER} step: it changes nothing and records, as the
 * numbers are revealed, who chose which. The steps that follow read them: "their number" is
 * {@code AmountThisWay.numberYouChose()} evaluated for each player, "the highest number"
 * {@code AmountThisWay.highestNumberChosen()}, "each player with the highest number"
 * {@code Subjects.playersWithGreatest(CHOOSE_NUMBER)}, "the player who revealed the fewest"
 * {@code Subjects.playersWithLeast(CHOOSE_NUMBER)}, ties included.
 *
 * @param choosers who chooses one number each; never a declared target
 * @param minimum  the least number that may be chosen
 * @param maximum  the greatest one, {@link Integer#MAX_VALUE} for any number
 */
public record SecretlyChooseNumberEffect(PlayerSubject choosers, int minimum, int maximum) implements CardEffect {

    public SecretlyChooseNumberEffect {
        Objects.requireNonNull(choosers, "choosers");
        if (choosers.declaresTarget()) {
            throw new IllegalArgumentException("Who chooses is no target of this step: " + choosers);
        }
        if (minimum < 0 || maximum < minimum) {
            throw new IllegalArgumentException("Not a range of numbers: " + minimum + " to " + maximum);
        }
    }

    /** "Each player secretly chooses a number", {@code minimum} or greater. */
    public static SecretlyChooseNumberEffect eachPlayer(int minimum) {
        return new SecretlyChooseNumberEffect(Subjects.eachPlayer(), minimum, Integer.MAX_VALUE);
    }
}
