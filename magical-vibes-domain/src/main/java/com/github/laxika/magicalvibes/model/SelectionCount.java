package com.github.laxika.magicalvibes.model;

/**
 * How many of the objects a {@link PendingInteraction.MultiPermanentChoice} or {@link PendingInteraction.CardPick} offers its
 * answer picks: between
 * {@code min} and {@code max} of them, or none at all when {@code noneAllowed} (a cost or option declined by choosing
 * nothing). A card pick holds it; a {@link MultiPermanentChoiceContext} declares it through
 * {@link MultiPermanentChoiceContext#selectionCount(int)}; the answer is checked against it before the choice is
 * cleared, and the AI's legal answers are built from it.
 */
public record SelectionCount(int min, int max, boolean noneAllowed) {

    public SelectionCount {
        if (min < 0 || max < min) {
            throw new IllegalArgumentException("Invalid selection count " + min + ".." + max);
        }
    }

    /** Any number from none up to {@code max}. */
    public static SelectionCount upTo(int max) {
        return new SelectionCount(0, max, false);
    }

    /** Exactly {@code count}. */
    public static SelectionCount exactly(int count) {
        return new SelectionCount(count, count, false);
    }

    /** At least {@code min} and at most {@code max}. */
    public static SelectionCount atLeast(int min, int max) {
        return new SelectionCount(min, Math.max(min, max), false);
    }

    /** Exactly {@code count}, or none to decline. */
    public static SelectionCount exactlyOrNone(int count) {
        return new SelectionCount(count, count, true);
    }

    /** Whether an answer of {@code size} objects is allowed. */
    public boolean allows(int size) {
        return size == 0 && noneAllowed || size >= min && size <= max;
    }

    /** Why an answer of {@code size} permanents is refused, for the error the answering player is shown. */
    public String refusal(int size) {
        return refusal(size, "permanent");
    }

    /** Why an answer of {@code size} objects, each a {@code noun}, is refused. */
    public String refusal(int size, String noun) {
        if (size > max) {
            return "Too many " + noun + "s selected: " + size + " > " + max;
        }
        String count = min == max ? "exactly " + min : "at least " + min;
        return "Must select " + count + " " + noun + (min == 1 ? "" : "s") + (noneAllowed ? " or none" : "");
    }
}
