package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;

import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The sacrifices a {@link TurnHistory} records: every permanent that left the battlefield because it was sacrificed
 * ({@link ZoneChangeCause#SACRIFICE}), wherever it went (a replacement can send a sacrificed permanent to exile, and
 * it is still sacrificed). Its controller as it left sacrificed it (CR 701.21a). A sacrificed permanent's
 * characteristics are read from its last-known snapshot, the effective card it left as (CR 608.2h), not the printed
 * card.
 */
public final class SacrificeHistory {

    private SacrificeHistory() {
    }

    /** The departures of sacrificed permanents, oldest first. */
    public static Stream<ZoneChangeEvent> sacrifices(TurnHistory history) {
        return history.events(ZoneChangeEvent.class)
                .filter(move -> move.leftBattlefield() && move.cause() == ZoneChangeCause.SACRIFICE);
    }

    /** The departures of the permanents {@code playerId} sacrificed, oldest first. */
    public static Stream<ZoneChangeEvent> sacrificesBy(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return Stream.empty();
        }
        return sacrifices(history).filter(move -> playerId.equals(move.controllerId()));
    }

    /** The cards of the permanents {@code playerId} sacrificed, each as it last existed on the battlefield. */
    public static Stream<Card> cardsSacrificedBy(TurnHistory history, UUID playerId) {
        return sacrificesBy(history, playerId).map(SacrificeHistory::lastKnownCard);
    }

    /** How many permanents {@code playerId} sacrificed whose last-known card matches {@code filter}. */
    public static int countSacrificedBy(TurnHistory history, UUID playerId, Predicate<Card> filter) {
        return (int) cardsSacrificedBy(history, playerId).filter(filter).count();
    }

    /** Whether {@code playerId} sacrificed a permanent. */
    public static boolean sacrificedBy(TurnHistory history, UUID playerId) {
        return sacrificesBy(history, playerId).findAny().isPresent();
    }

    /** Whether {@code playerId} sacrificed a permanent whose last-known card matches {@code filter}. */
    public static boolean sacrificedBy(TurnHistory history, UUID playerId, Predicate<Card> filter) {
        return cardsSacrificedBy(history, playerId).anyMatch(filter);
    }

    /** The card a sacrificed permanent left as: its last-known effective card, or its physical card without one. */
    public static Card lastKnownCard(ZoneChangeEvent departure) {
        return departure.permanent() != null ? departure.permanent().getCard() : departure.card();
    }
}
