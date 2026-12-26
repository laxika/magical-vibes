package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.SaturatingMath;

/** How one number compares with another ("N or more", "less than ..."). */
public enum Comparison {
    LESS_THAN("less than"),
    AT_MOST("at most"),
    EXACTLY("exactly"),
    AT_LEAST("at least"),
    GREATER_THAN("greater than");

    private final String words;

    Comparison(String words) {
        this.words = words;
    }

    /** Whether {@code value} compares this way with {@code other}. */
    public boolean holds(int value, int other) {
        return switch (this) {
            case LESS_THAN -> value < other;
            case AT_MOST -> value <= other;
            case EXACTLY -> value == other;
            case AT_LEAST -> value >= other;
            case GREATER_THAN -> value > other;
        };
    }

    /** The number from which on every larger value compares with {@code other} the same way: a count can stop there. */
    public int decidedAt(int other) {
        return switch (this) {
            case LESS_THAN, AT_LEAST -> other;
            case AT_MOST, EXACTLY, GREATER_THAN -> SaturatingMath.add(other, 1);
        };
    }

    /** The comparison in words, for the game log. */
    public String words() {
        return words;
    }
}
