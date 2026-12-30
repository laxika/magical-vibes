package com.github.laxika.magicalvibes.model;

/** The number of objects a cost takes, as its text names it. */
public final class CountWords {

    private CountWords() {
    }

    /** "two", "three" … for the small counts a cost names, else the digits. */
    public static String of(int count) {
        return switch (count) {
            case 2 -> "two";
            case 3 -> "three";
            case 4 -> "four";
            case 5 -> "five";
            default -> String.valueOf(count);
        };
    }
}
