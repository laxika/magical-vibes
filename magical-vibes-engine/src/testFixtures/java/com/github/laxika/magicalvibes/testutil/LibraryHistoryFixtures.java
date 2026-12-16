package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;

import java.util.List;
import java.util.UUID;

/**
 * Sets up the draws, discards, cyclings, scries, surveils and library searches that already happened this turn:
 * records them in the turn history ({@link GameData#turnHistory()}) without performing them or matching them against
 * triggers, so "if you drew two or more cards this turn" and "a card you discarded this turn" read them as they read
 * real ones.
 */
public final class LibraryHistoryFixtures {

    private LibraryHistoryFixtures() {
    }

    /** Records that {@code playerId} drew {@code count} cards this turn, no card known of. */
    public static void drew(GameData gd, UUID playerId, int count) {
        for (int i = 0; i < count; i++) {
            drewCard(gd, playerId, null);
        }
    }

    /** Records that {@code playerId} drew {@code card} this turn ({@code null} for no card known of). */
    public static void drewCard(GameData gd, UUID playerId, Card card) {
        gd.recordEarlierThisTurn(new LibraryEvent.Drew(playerId, card, false,
                LibraryHistory.cardsDrawn(gd.turnHistory(), playerId) + 1));
    }

    /** Records that {@code playerId} discarded {@code count} cards this turn, no card known of. */
    public static void discarded(GameData gd, UUID playerId, int count) {
        for (int i = 0; i < count; i++) {
            gd.recordEarlierThisTurn(new LibraryEvent.Discarded(playerId, null, false, false, true));
        }
    }

    /**
     * Records that {@code playerId} discarded {@code card}, which the test has already put into their graveyard, this
     * turn: the card's move from the hand into the graveyard by the discard, and the discard.
     */
    public static void discardedCard(GameData gd, UUID playerId, Card card) {
        discardedCard(gd, playerId, card, false, false);
    }

    /**
     * Records that {@code playerId} discarded {@code card}, which the test has already put into their graveyard, this
     * turn because of a spell or ability an opponent controlled.
     */
    public static void discardedCardByOpponent(GameData gd, UUID playerId, Card card) {
        discardedCard(gd, playerId, card, false, true);
    }

    /** Records that {@code playerId} cycled {@code card}, already in their graveyard, this turn. */
    public static void cycledCard(GameData gd, UUID playerId, Card card) {
        discardedCard(gd, playerId, card, true, false);
    }

    /** Records that {@code playerId} cycled {@code count} stand-in nonland cards this turn. */
    public static void cycled(GameData gd, UUID playerId, int count) {
        for (int i = 0; i < count; i++) {
            Card card = new Card();
            card.setName("Cycled Card");
            card.setType(CardType.INSTANT);
            gd.recordEarlierThisTurn(new LibraryEvent.Discarded(playerId, card, true, false, true));
        }
    }

    private static void discardedCard(GameData gd, UUID playerId, Card card, boolean cycled,
                                      boolean causedByOpponent) {
        // What already happened (the card added to the graveyard by the test) comes first: drained, it precedes this.
        gd.drainRulesEvents();
        gd.recordEarlierThisTurn(new ZoneChangeEvent(card, playerId, Zone.HAND, Zone.GRAVEYARD,
                ZoneChangeCause.DISCARD, null, null));
        gd.recordEarlierThisTurn(new LibraryEvent.Discarded(playerId, card, cycled, causedByOpponent, true));
    }

    /** Records that {@code playerId} scried this turn. */
    public static void scried(GameData gd, UUID playerId) {
        gd.recordEarlierThisTurn(new LibraryEvent.Scried(playerId, 0, 0));
    }

    /** Records that {@code playerId} surveilled this turn. */
    public static void surveilled(GameData gd, UUID playerId) {
        gd.recordEarlierThisTurn(new LibraryEvent.Surveilled(playerId,
                !LibraryHistory.surveilled(gd.turnHistory(), playerId)));
    }

    /** Records that {@code playerId} searched their library this turn. */
    public static void searched(GameData gd, UUID playerId) {
        gd.recordEarlierThisTurn(new LibraryEvent.Searched(playerId));
    }

    /** The players who searched their library this turn, each once, in the order they first did. */
    public static List<UUID> searchers(GameData gd) {
        return gd.turnHistory().events(LibraryEvent.Searched.class).map(LibraryEvent.Searched::playerId)
                .distinct().toList();
    }
}
