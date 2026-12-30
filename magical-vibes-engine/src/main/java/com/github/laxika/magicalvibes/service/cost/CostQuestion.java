package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CountWords;

import java.util.List;
import java.util.Objects;

/**
 * What a cost asks its payer to choose ({@link CostHandler#question}): between {@code minimum} and {@code maximum} of
 * {@code candidates}, which together have at least {@code minimumTotalPower}, {@code minimumTotalManaValue}
 * ({@code null} for none) or {@code minimumCardTypes} card types where the cost asks for a total.
 *
 * @param objects what is chosen as the question names it: with its number for an exact one ("two lands", "a creature"),
 *                else the plural its bounds go before ("untapped creatures")
 * @param use     what the cost does with it ("to sacrifice")
 */
public record CostQuestion(CostObjects candidates, int minimum, int maximum, int minimumTotalPower,
                           Integer minimumTotalManaValue, int minimumCardTypes, String objects, String use) {

    public CostQuestion {
        Objects.requireNonNull(candidates, "candidates");
        Objects.requireNonNull(objects, "objects");
        Objects.requireNonNull(use, "use");
    }

    /** Exactly {@code count} of {@code candidates}, {@code objects} naming that many. */
    public static CostQuestion exactly(int count, CostObjects candidates, String objects, String use) {
        return between(count, count, candidates, objects, use);
    }

    /** Any number of {@code candidates}, none included. */
    public static CostQuestion anyNumber(CostObjects candidates, String objects, String use) {
        return between(0, Integer.MAX_VALUE, candidates, objects, use);
    }

    /** Between {@code minimum} and {@code maximum} of {@code candidates}. */
    public static CostQuestion between(int minimum, int maximum, CostObjects candidates, String objects, String use) {
        return new CostQuestion(candidates, minimum, maximum, 0, null, 0, objects, use);
    }

    /** This question offering only {@code newCandidates}. */
    public CostQuestion offering(CostObjects newCandidates) {
        return new CostQuestion(newCandidates, minimum, maximum, minimumTotalPower, minimumTotalManaValue,
                minimumCardTypes, objects, use);
    }

    /** This question taking at least {@code least} objects, more than {@link #maximum} when it can't be paid. */
    public CostQuestion atLeast(int least) {
        return bounded(Math.max(minimum, least), maximum);
    }

    /** This question taking at most {@code most} objects, one or more. */
    public CostQuestion atMost(int most) {
        return bounded(Math.min(minimum, most), Math.min(maximum, most));
    }

    /** This question with new bounds; one that is left no choice of how many says the number with its objects. */
    private CostQuestion bounded(int newMinimum, int newMaximum) {
        boolean numbered = !total() && maximum > 1 && minimum != maximum
                && (newMaximum == 1 || newMinimum == newMaximum);
        String named = !numbered ? objects
                : newMaximum == 1 ? "one of the " + objects : CountWords.of(newMaximum) + " " + objects;
        return new CostQuestion(candidates, newMinimum, newMaximum, minimumTotalPower, minimumTotalManaValue,
                minimumCardTypes, named, use);
    }

    /**
     * The question as its payer reads it, up to what it is asked for: "Choose two lands to sacrifice", "You may choose
     * a creature to sacrifice", "Choose any number of untapped creatures to tap".
     */
    public String sentence() {
        return (minimum == 0 && (maximum == 1 || total()) ? "You may choose " : "Choose ") + number() + objects + " "
                + use;
    }

    private boolean total() {
        return minimumTotalPower > 0 || minimumTotalManaValue != null || minimumCardTypes > 0;
    }

    /** The bounds that go before {@link #objects} when they are a range. */
    private String number() {
        if (total() || maximum <= 1 || minimum == maximum) {
            return "";
        }
        if (minimum == 0) {
            return maximum == Integer.MAX_VALUE ? "any number of " : "up to " + CountWords.of(maximum) + " ";
        }
        return maximum == Integer.MAX_VALUE ? atLeast() + " or more "
                : atLeast() + " to " + CountWords.of(maximum) + " ";
    }

    private String atLeast() {
        return minimum == 1 ? "one" : CountWords.of(minimum);
    }
}
