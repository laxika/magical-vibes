package com.github.laxika.magicalvibes.model.filter;

import java.util.Objects;

/**
 * Matches a player who controls a number of permanents matching {@code filter} within a range: by default a permanent
 * ("each player who controls a permanent named Bonder's Ornament"; with {@code Subjects.except}, "each opponent who
 * doesn't control a legendary creature or planeswalker"), or with {@link #atLeast} / {@link #atMost} "each player who
 * controls six or more lands", "each player who controls four or fewer lands", counted as the predicate is judged.
 *
 * @param filter which permanents count
 * @param min    the fewest the player controls
 * @param max    the most the player controls
 */
public record PlayerControlsPermanentPredicate(PermanentPredicate filter, int min, int max) implements PlayerPredicate {

    public PlayerControlsPermanentPredicate {
        Objects.requireNonNull(filter, "filter");
        if (min < 0 || max < min) {
            throw new IllegalArgumentException("A count range from " + min + " to " + max);
        }
    }

    /** A player who controls a permanent matching {@code filter}. */
    public PlayerControlsPermanentPredicate(PermanentPredicate filter) {
        this(filter, 1, Integer.MAX_VALUE);
    }

    /** "Each player who controls {@code count} or more [permanents]". */
    public static PlayerControlsPermanentPredicate atLeast(int count, PermanentPredicate filter) {
        return new PlayerControlsPermanentPredicate(filter, count, Integer.MAX_VALUE);
    }

    /** "Each player who controls {@code count} or fewer [permanents]". */
    public static PlayerControlsPermanentPredicate atMost(int count, PermanentPredicate filter) {
        return new PlayerControlsPermanentPredicate(filter, 0, count);
    }
}
