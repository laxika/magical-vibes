package com.github.laxika.magicalvibes.model;

import java.util.Objects;

/**
 * What a cost record says about how it is paid as a cost of a spell: what is done with the objects its payment names
 * ({@link CostPayment}), of which kinds and how many, and whether X is part of the cost. Only what the record itself
 * says: a number that depends on the game or on the cast (an X, "any number", half of them) is {@link #OPEN}, and which
 * objects there are is the cost's handler's to answer.
 *
 * @param action         what the cost does with the objects, {@code null} when it takes none
 * @param label          what the cost asks for, as a player reads it, {@code null} when it names none
 * @param count          how many objects it asks for, or {@link #OPEN}
 * @param permanents     how many permanents its payment may name
 * @param handCards      how many hand cards its payment may name
 * @param graveyardCards how many graveyard cards its payment may name
 * @param includesX      whether what it takes or pays depends on the X the cast announces (CR 107.3a, 107.3b)
 */
public record PaidWith(CostAction action, String label, int count, Takes permanents, Takes handCards,
                       Takes graveyardCards, boolean includesX) {

    /** The {@link #count} of a cost that says no fixed number of objects. */
    public static final int OPEN = 0;

    /**
     * Paid without naming an object: with mana, life or another resource, with the source itself, or with objects no
     * one chooses (a whole hand, the top cards of a library, cards at random).
     */
    public static final PaidWith NOTHING = new PaidWith(null, null, OPEN, Takes.NONE, Takes.NONE, Takes.NONE, false);

    /**
     * No spell is cast for this cost: only an ability or a resolving effect asks for it, and has its objects chosen
     * without a {@link CostPayment}. A spell that lists one is refused rather than cast without paying it.
     */
    public static final PaidWith NOT_FOR_SPELLS = new PaidWith(null, "not a cost of a spell", OPEN, Takes.NONE,
            Takes.NONE, Takes.NONE, false);

    public PaidWith {
        Objects.requireNonNull(permanents, "permanents");
        Objects.requireNonNull(handCards, "handCards");
        Objects.requireNonNull(graveyardCards, "graveyardCards");
        if (action == null && (permanents != Takes.NONE || handCards != Takes.NONE || graveyardCards != Takes.NONE)) {
            throw new IllegalArgumentException("A cost that takes objects says what it does with them");
        }
    }

    /** Paid with {@code permanents} permanents, {@code count} of them. */
    public static PaidWith permanents(CostAction action, String label, int count, Takes permanents) {
        return new PaidWith(action, label, count, permanents, Takes.NONE, Takes.NONE, false);
    }

    /** Paid with one permanent. */
    public static PaidWith permanent(CostAction action, String label) {
        return permanents(action, label, 1, Takes.ONE);
    }

    /** Paid with {@code count} cards of the payer's hand; {@link #OPEN} for any number. */
    public static PaidWith handCards(CostAction action, String label, int count) {
        return new PaidWith(action, label, count, Takes.NONE, count == 1 ? Takes.ONE : Takes.ANY, Takes.NONE, false);
    }

    /** Paid by exiling {@code count} cards of a graveyard; {@link #OPEN} for any number. */
    public static PaidWith graveyardCards(String label, int count) {
        return new PaidWith(CostAction.EXILE_FROM_GRAVEYARD, label, count, Takes.NONE, Takes.NONE, Takes.ANY, false);
    }

    /** Paid with {@code count} permanents or cards of the payer's hand, each up to {@code each}. */
    public static PaidWith permanentsOrHandCards(CostAction action, String label, int count, Takes each) {
        return new PaidWith(action, label, count, each, each, Takes.NONE, false);
    }

    /** Paid with a resource instead of objects, by {@code action}: a side of an "[A] or [B]" cost a cast can announce. */
    public static PaidWith resource(CostAction action) {
        return new PaidWith(action, null, OPEN, Takes.NONE, Takes.NONE, Takes.NONE, false);
    }

    /** This, for a cost X is part of when {@code x}. */
    public PaidWith includingX(boolean x) {
        return new PaidWith(action, label, count, permanents, handCards, graveyardCards, x);
    }

    /** Whether its payment names objects. */
    public boolean takesObjects() {
        return permanents != Takes.NONE || handCards != Takes.NONE || graveyardCards != Takes.NONE;
    }
}
