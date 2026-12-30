package com.github.laxika.magicalvibes.model;

/** The words that go before the objects a cost takes, as its text names them. */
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

    /** "a creature", "an Island"; a noun that already has its determiner ("another creature") as it is. */
    public static String withArticle(String noun) {
        if (noun.startsWith("another ") || noun.startsWith("a ") || noun.startsWith("an ")
                || noun.startsWith("that ")) {
            return noun;
        }
        return ("aeiou".indexOf(Character.toLowerCase(noun.charAt(0))) >= 0 ? "an " : "a ") + noun;
    }
}
