package com.github.laxika.magicalvibes.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Cards one player discards together that wait in hand while the player decides, for each card a replacement applies
 * to, whether it goes on top of their library instead of into their graveyard (Library of Leng).
 *
 * @param playerId         the player who discards
 * @param cards            the cards, in the order they are discarded
 * @param causedByOpponent whether an opponent's spell or ability causes the discard
 * @param askedCardIds     the cards the player is asked about
 * @param answers          the answers so far: whether the card goes on top of the library
 * @param cardLogEnd       how the log line of each card ends (" at random."), or {@code null} for no line per card
 * @param summaryLog       the one log line of the whole discard, or {@code null} for none
 */
public record PendingDiscard(UUID playerId, List<Card> cards, boolean causedByOpponent, List<UUID> askedCardIds,
                             Map<UUID, Boolean> answers, String cardLogEnd, String summaryLog) {

    public PendingDiscard {
        cards = List.copyOf(cards);
        askedCardIds = List.copyOf(askedCardIds);
        answers = Map.copyOf(answers);
    }

    /** Whether the player still has to answer for {@code cardId}. */
    public boolean awaits(UUID cardId) {
        return askedCardIds.contains(cardId) && !answers.containsKey(cardId);
    }

    /** Whether the player still has to answer for a card. */
    public boolean awaitsAnswer() {
        return answers.size() < askedCardIds.size();
    }

    /** Whether the player put {@code cardId} on top of their library instead of into their graveyard. */
    public boolean goesOnLibrary(UUID cardId) {
        return answers.getOrDefault(cardId, false);
    }

    /** This discard with the player's answer for {@code cardId}. */
    public PendingDiscard withAnswer(UUID cardId, boolean onLibrary) {
        Map<UUID, Boolean> updated = new HashMap<>(answers);
        updated.put(cardId, onLibrary);
        return new PendingDiscard(playerId, cards, causedByOpponent, askedCardIds, updated, cardLogEnd, summaryLog);
    }
}
