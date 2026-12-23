package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.SelfOutsideBattlefieldCreatureEffect;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The cards a {@link TurnHistory} records moving between zones: put into a graveyard, a hand or exile, or leaving a
 * graveyard, from wherever and however they moved. Each zone change is read card by card ({@link CardMove}): a merged
 * or melded permanent that leaves the battlefield moves each of its cards. A card's characteristics are those of the
 * physical card that moved, which is what it is in its new zone.
 *
 * <p>Every arrival is a new object (CR 400.7), so a card put into a graveyard twice this turn was put there twice,
 * and "a card put into a graveyard this turn" is a card whose latest move this turn is that arrival
 * ({@link #stayedSinceArrival}): once it leaves, the card is a new object that was not.
 */
public final class ZoneMoveHistory {

    private ZoneMoveHistory() {
    }

    /**
     * One card's zone change.
     *
     * @param card    the physical card that moved
     * @param ownerId its owner, whose graveyard, hand or library it went to, or {@code null} when unknown
     * @param from    the zone it left, or {@code null} when it came from outside the game or nothing knew where it was
     * @param to      the zone it went to
     * @param cause   how it moved
     * @param leftAsToken whether it left the battlefield as a token a continuous effect made of its card (Intangible
     *                Vibes), which ceases to exist in its new zone like any token (CR 111.7)
     * @param fromHolderId the player whose graveyard, hand or library it left ({@link ZoneChangeEvent#fromHolderId}),
     *                or {@code null} when it left a shared zone or none
     */
    public record CardMove(Card card, UUID ownerId, Zone from, Zone to, ZoneChangeCause cause, boolean leftAsToken,
                           UUID fromHolderId) {

        /**
         * Whether the card changed zones: went to another kind of zone, or to another player's zone of the kind it
         * left, as each player's graveyard, hand and library is a zone of its own (CR 400.1).
         */
        public boolean changedZone() {
            return from != to || fromHolderId != null && !fromHolderId.equals(ownerId);
        }

        /** Whether the card is a token that isn't also a card (CR 111.7); a token is not a card in any zone. */
        public boolean isToken() {
            return leftAsToken || card.isToken() && !card.isTokenCard();
        }

        /** Whether the card is a permanent card: an artifact, battle, creature, enchantment, land or planeswalker. */
        public boolean isPermanentCard() {
            return Arrays.stream(CardType.values()).anyMatch(type -> type.isPermanentType() && card.hasType(type));
        }

        /** Whether the card is a creature card, or one its own ability makes a creature off the battlefield (Grist). */
        public boolean isCreatureCard() {
            return card.hasType(CardType.CREATURE)
                    || card.getStaticEffects().stream()
                            .anyMatch(SelfOutsideBattlefieldCreatureEffect.class::isInstance);
        }

        /** Whether the card came from a library. */
        public boolean fromLibrary() {
            return from == Zone.LIBRARY;
        }

        /** Whether the card was milled (CR 701.17a). */
        public boolean milled() {
            return cause == ZoneChangeCause.MILL;
        }

        private boolean ownedBy(UUID playerId) {
            return playerId == null || playerId.equals(ownerId);
        }

        /** Whether the zone it left is {@code playerId}'s (any player's when {@code null}), or it is when shared. */
        private boolean leftZoneOf(UUID playerId) {
            return playerId == null || playerId.equals(fromHolderId != null ? fromHolderId : ownerId);
        }
    }

    /** Every card move, oldest first, tokens included. */
    public static Stream<CardMove> cardMoves(TurnHistory history) {
        return history.events(ZoneChangeEvent.class).flatMap(ZoneMoveHistory::cardMoves);
    }

    private static Stream<CardMove> cardMoves(ZoneChangeEvent move) {
        List<Card> cards = move.leftBattlefield() && move.permanent() != null
                ? move.permanent().cardsLeavingBattlefield()
                : List.of(move.card());
        boolean leftAsToken = move.leftBattlefield() && DepartureHistory.wasToken(move);
        return cards.stream().map(card -> new CardMove(card, move.ownerId(), move.from(), move.to(), move.cause(),
                leftAsToken, move.fromHolderId()));
    }

    /**
     * The nontoken cards put into zone {@code to} of {@code ownerId} (of any player when {@code null}) from another
     * zone, oldest first, each arrival counted.
     */
    public static Stream<CardMove> arrivals(TurnHistory history, UUID ownerId, Zone to) {
        return cardMoves(history).filter(move -> move.to() == to && move.changedZone() && !move.isToken()
                && move.ownedBy(ownerId));
    }

    /** How many times a nontoken card matching {@code filter} was put into zone {@code to} of {@code ownerId}. */
    public static int countArrivals(TurnHistory history, UUID ownerId, Zone to, Predicate<CardMove> filter) {
        return (int) arrivals(history, ownerId, to).filter(filter).count();
    }

    /** Whether a nontoken card matching {@code filter} was put into zone {@code to} of {@code ownerId}. */
    public static boolean anyArrival(TurnHistory history, UUID ownerId, Zone to, Predicate<CardMove> filter) {
        return arrivals(history, ownerId, to).anyMatch(filter);
    }

    /**
     * The cards, tokens included, that left zone {@code from} of {@code ownerId} (of any player when {@code null})
     * for another zone, oldest first.
     */
    public static Stream<CardMove> departures(TurnHistory history, UUID ownerId, Zone from) {
        return cardMoves(history).filter(move -> move.from() == from && move.changedZone() && move.leftZoneOf(ownerId));
    }

    /**
     * Whether the latest move of card {@code cardId} this turn put it into zone {@code to} and matches {@code filter}:
     * the card is the object that arrival made (CR 400.7). A card that has left since, even to come back by a move
     * that doesn't match, no longer qualifies.
     */
    public static boolean stayedSinceArrival(TurnHistory history, UUID cardId, Zone to, Predicate<CardMove> filter) {
        if (cardId == null) {
            return false;
        }
        CardMove latest = cardMoves(history).filter(move -> cardId.equals(move.card().getId()))
                .reduce((earlier, later) -> later).orElse(null);
        return latest != null && latest.to() == to && latest.changedZone() && !latest.isToken() && filter.test(latest);
    }

    /**
     * Whether card {@code cardId}'s latest move this turn put it onto the stack to be cast (CR 601.2a) from zone
     * {@code from}, which a move matching {@code filter} had put it into this turn: a spell cast "from among cards put
     * into your hand this turn".
     */
    public static boolean castSinceArrival(TurnHistory history, UUID cardId, Zone from, Predicate<CardMove> filter) {
        if (cardId == null) {
            return false;
        }
        List<CardMove> moves = cardMoves(history).filter(move -> cardId.equals(move.card().getId())).toList();
        if (moves.size() < 2) {
            return false;
        }
        CardMove cast = moves.getLast();
        CardMove arrival = moves.get(moves.size() - 2);
        return cast.from() == from && cast.to() == Zone.STACK && cast.cause() == ZoneChangeCause.CAST
                && arrival.to() == from && arrival.changedZone() && !arrival.isToken() && filter.test(arrival);
    }

    /**
     * Whether card {@code cardId} is in the graveyard of {@code ownerId} as the object a move matching {@code filter}
     * put there this turn ({@link #stayedSinceArrival}): "a card put into a graveyard this turn".
     */
    public static boolean inGraveyardSinceArrival(TurnHistory history, UUID ownerId, UUID cardId,
                                                  Predicate<CardMove> filter) {
        return ownerId != null && stayedSinceArrival(history, cardId, Zone.GRAVEYARD,
                move -> ownerId.equals(move.ownerId()) && filter.test(move));
    }

    /**
     * The ids of the cards of {@code ownerId} (of any player when {@code null}) whose latest move this turn put them
     * into zone {@code to} and matches {@code filter} ({@link #stayedSinceArrival}), in arrival order.
     */
    public static Set<UUID> cardIdsStayedSinceArrival(TurnHistory history, UUID ownerId, Zone to,
                                                      Predicate<CardMove> filter) {
        return latestMoves(history).values().stream()
                .filter(move -> move.to() == to && move.changedZone() && !move.isToken() && move.ownedBy(ownerId)
                        && filter.test(move))
                .map(move -> move.card().getId())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * The ids of the cards in each player's graveyard as the object a move this turn put there
     * ({@link #stayedSinceArrival}), by that player, in arrival order.
     */
    public static Map<UUID, Set<UUID>> cardIdsInGraveyardsSinceArrival(TurnHistory history) {
        Map<UUID, Set<UUID>> byOwner = new LinkedHashMap<>();
        latestMoves(history).values().stream()
                .filter(move -> move.to() == Zone.GRAVEYARD && move.changedZone() && !move.isToken()
                        && move.ownerId() != null)
                .forEach(move -> byOwner.computeIfAbsent(move.ownerId(), ignored -> new LinkedHashSet<>())
                        .add(move.card().getId()));
        return byOwner;
    }

    /** Each moved card's latest move this turn, by card id, in the order of those moves. */
    private static Map<UUID, CardMove> latestMoves(TurnHistory history) {
        Map<UUID, CardMove> latest = new LinkedHashMap<>();
        cardMoves(history).forEach(move -> {
            latest.remove(move.card().getId());
            latest.put(move.card().getId(), move);
        });
        return latest;
    }
}
