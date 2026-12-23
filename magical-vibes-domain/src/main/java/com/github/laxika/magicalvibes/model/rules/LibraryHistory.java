package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The draws, discards, cyclings, scries, surveils and library searches a {@link TurnHistory} records
 * ({@link LibraryEvent}).
 *
 * <p>A draw is a card put into its player's hand by drawing it (CR 121.1); a draw a replacement effect replaced is not
 * one, and is never emitted as one. A discard is credited to the player who discarded (CR 701.9a); cycling discards the
 * card (CR 702.29a), so a cycled card is a discarded one too. A scry or surveil counts even when the library was empty;
 * a search counts only when the player searched their own library.
 *
 * <p>"A card discarded this turn" ({@link #discardedCardIdsInGraveyard}) is a card whose latest move this turn put it
 * into a graveyard by being discarded ({@link ZoneMoveHistory#stayedSinceArrival}): once it leaves the graveyard it is
 * a new object (CR 400.7) that was not discarded. "A card surveilled this turn" ({@link #surveilledIntoGraveyard})
 * likewise.
 *
 * <p>The draw counts, read by draw restrictions and the layered pass, are answered from a {@link TurnHistory#fold}.
 */
public final class LibraryHistory {

    /**
     * The cards each player drew, oldest first, by player: the card's id, or {@code null} for a draw no card is known
     * of.
     */
    private static final TurnHistory.Fold<Map<UUID, List<UUID>>> DRAWN_BY_PLAYER = new TurnHistory.Fold<>() {
        @Override
        public Map<UUID, List<UUID>> empty() {
            return new HashMap<>();
        }

        @Override
        public Map<UUID, List<UUID>> copy(Map<UUID, List<UUID>> answer) {
            Map<UUID, List<UUID>> copy = new HashMap<>();
            answer.forEach((playerId, cardIds) -> copy.put(playerId, new ArrayList<>(cardIds)));
            return copy;
        }

        @Override
        public void add(Map<UUID, List<UUID>> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof LibraryEvent.Drew drew) {
                answer.computeIfAbsent(drew.playerId(), ignored -> new ArrayList<>())
                        .add(drew.card() == null ? null : drew.card().getId());
            }
        }
    };

    private LibraryHistory() {
    }

    /** How many cards {@code playerId} drew. */
    public static int cardsDrawn(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return 0;
        }
        List<UUID> drawn = history.fold(DRAWN_BY_PLAYER).get(playerId);
        return drawn == null ? 0 : drawn.size();
    }

    /** The ids of the cards {@code playerId} drew, oldest first. */
    public static List<UUID> drawnCardIds(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return List.of();
        }
        return history.fold(DRAWN_BY_PLAYER).getOrDefault(playerId, List.of()).stream().filter(Objects::nonNull)
                .toList();
    }

    /** How many cards each player who drew this turn drew, by player. */
    public static Map<UUID, Integer> cardsDrawnByPlayer(TurnHistory history) {
        Map<UUID, Integer> counts = new HashMap<>();
        history.fold(DRAWN_BY_PLAYER).forEach((playerId, drawn) -> counts.put(playerId, drawn.size()));
        return counts;
    }

    /** The discards {@code playerId} made, cyclings included, oldest first. */
    public static Stream<LibraryEvent.Discarded> discardsBy(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return Stream.empty();
        }
        return history.events(LibraryEvent.Discarded.class).filter(discard -> playerId.equals(discard.playerId()));
    }

    /** How many cards {@code playerId} discarded, cyclings included. */
    public static int countDiscarded(TurnHistory history, UUID playerId) {
        return (int) discardsBy(history, playerId).count();
    }

    /** Whether {@code playerId} discarded a card. */
    public static boolean discarded(TurnHistory history, UUID playerId) {
        return discardsBy(history, playerId).findAny().isPresent();
    }

    /** Whether any player discarded a card. */
    public static boolean anyDiscarded(TurnHistory history) {
        return history.events(LibraryEvent.Discarded.class).findAny().isPresent();
    }

    /**
     * How many nonland cards {@code playerId} discarded, as they were discarded; one put into a library unrevealed is
     * none (CR 701.9c).
     */
    public static int countNonlandDiscarded(TurnHistory history, UUID playerId) {
        return (int) discardsBy(history, playerId)
                .filter(discard -> discard.card() != null && !discard.unrevealed()
                        && !discard.card().hasType(CardType.LAND)).count();
    }

    /** How many cards {@code playerId} cycled (CR 702.29a). */
    public static int countCycled(TurnHistory history, UUID playerId) {
        return (int) discardsBy(history, playerId).filter(discard -> discard.cycled() && discard.card() != null)
                .count();
    }

    /**
     * The ids of the nontoken cards {@code playerId} discarded, cyclings included, that are still in a graveyard as
     * the object the discard put there (CR 400.7), in discard order.
     */
    public static Set<UUID> discardedCardIdsInGraveyard(TurnHistory history, UUID playerId) {
        return discardedCardIdsInGraveyard(history, playerId, discard -> true);
    }

    /**
     * The ids of the nontoken cards {@code playerId} discarded because of a spell or ability an opponent controlled
     * that are still in a graveyard as the object the discard put there (CR 400.7), in discard order.
     */
    public static Set<UUID> discardedByOpponentCardIdsInGraveyard(TurnHistory history, UUID playerId) {
        return discardedCardIdsInGraveyard(history, playerId, LibraryEvent.Discarded::causedByOpponent);
    }

    /**
     * Whether {@code cardId} is a nontoken card {@code playerId} discarded, cyclings included, still in a graveyard as
     * the object the discard put there (CR 400.7).
     */
    public static boolean discardedAndInGraveyard(TurnHistory history, UUID playerId, UUID cardId) {
        return cardId != null && discardedCardIdsInGraveyard(history, playerId).contains(cardId);
    }

    private static Set<UUID> discardedCardIdsInGraveyard(TurnHistory history, UUID playerId,
                                                         Predicate<LibraryEvent.Discarded> filter) {
        Set<UUID> discardedIds = discardsBy(history, playerId).filter(filter)
                .filter(discard -> discard.card() != null && !discard.card().isToken())
                .map(discard -> discard.card().getId())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (discardedIds.isEmpty()) {
            return discardedIds;
        }
        Set<UUID> inGraveyard = ZoneMoveHistory.cardIdsStayedSinceArrival(history, null, Zone.GRAVEYARD,
                move -> move.cause() == ZoneChangeCause.DISCARD);
        discardedIds.retainAll(inGraveyard);
        return discardedIds;
    }

    /** Whether {@code playerId} scried (CR 701.22a). */
    public static boolean scried(TurnHistory history, UUID playerId) {
        return playerId != null && history.events(LibraryEvent.Scried.class)
                .anyMatch(scry -> playerId.equals(scry.playerId()));
    }

    /** Whether {@code playerId} surveilled (CR 701.25a). */
    public static boolean surveilled(TurnHistory history, UUID playerId) {
        return playerId != null && history.events(LibraryEvent.Surveilled.class)
                .anyMatch(surveil -> playerId.equals(surveil.playerId()));
    }

    /**
     * Whether card {@code cardId} of {@code ownerId} is in their graveyard as the object a surveil put there
     * ({@link ZoneChangeCause#SURVEIL}, CR 400.7).
     */
    public static boolean surveilledIntoGraveyard(TurnHistory history, UUID ownerId, UUID cardId) {
        return ZoneMoveHistory.inGraveyardSinceArrival(history, ownerId, cardId,
                move -> move.cause() == ZoneChangeCause.SURVEIL);
    }

    /** Whether {@code playerId} searched their own library (CR 701.23a). */
    public static boolean searched(TurnHistory history, UUID playerId) {
        return playerId != null && history.events(LibraryEvent.Searched.class)
                .anyMatch(search -> playerId.equals(search.playerId()));
    }
}
