package com.github.laxika.magicalvibes.model.filter;

import java.util.Objects;

/**
 * Matches a nontoken card in its owner's graveyard by how and since when it is there: "a creature card in a graveyard
 * that was put there from the battlefield this turn", "a card that was milled this turn", "that wasn't put there this
 * combat" (negated). What counts is its latest move, so a card that left the graveyard and came back is judged by how it
 * came back (CR 400.7). Needs the {@code GameData} overload and the card's owner.
 *
 * @param way   how it was put there
 * @param since since when
 */
public record CardPutIntoGraveyardPredicate(Way way, Since since) implements CardPredicate {

    /** How a card was put into a graveyard. */
    public enum Way {
        /** "Put there from anywhere". */
        FROM_ANYWHERE("card put into a graveyard"),
        FROM_BATTLEFIELD("card put into a graveyard from the battlefield"),
        /** "From anywhere other than the battlefield". */
        FROM_ELSEWHERE_THAN_BATTLEFIELD("card put into a graveyard from a non-battlefield zone"),
        /** "Put there from a library", milled or not. */
        FROM_LIBRARY("card put into a graveyard from a library"),
        /** Milled (CR 701.17a), which a surveilled card or one an effect puts there isn't. */
        MILLED("card milled"),
        /** Discarded, cycled included. */
        DISCARDED("card discarded");

        private final String description;

        Way(String description) {
            this.description = description;
        }
    }

    /** Since when a card is in a graveyard. */
    public enum Since {
        THIS_TURN("this turn"),
        THIS_COMBAT("this combat");

        private final String description;

        Since(String description) {
            this.description = description;
        }
    }

    public CardPutIntoGraveyardPredicate {
        Objects.requireNonNull(way, "way");
        Objects.requireNonNull(since, "since");
        if (since == Since.THIS_COMBAT && way != Way.FROM_ANYWHERE) {
            throw new IllegalArgumentException("A combat keeps no record of how a card was put there: " + way);
        }
    }

    /** "Put there from anywhere this turn". */
    public static CardPutIntoGraveyardPredicate thisTurn() {
        return thisTurn(Way.FROM_ANYWHERE);
    }

    /** "Put there [way] this turn". */
    public static CardPutIntoGraveyardPredicate thisTurn(Way way) {
        return new CardPutIntoGraveyardPredicate(way, Since.THIS_TURN);
    }

    /** "Put there this combat". */
    public static CardPutIntoGraveyardPredicate thisCombat() {
        return new CardPutIntoGraveyardPredicate(Way.FROM_ANYWHERE, Since.THIS_COMBAT);
    }

    /** What it matches: "card put into a graveyard this turn". */
    public String description() {
        return way.description + " " + since.description;
    }
}
