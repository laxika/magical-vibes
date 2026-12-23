package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The permanents a {@link TurnHistory} records entering the battlefield, and the tokens created among them.
 *
 * <p>An entry is read as the permanent entered: its controller then, and its characteristics then
 * ({@link ZoneChangeEvent#enteredAs}), so a creature that later stops being one still entered as a creature. A
 * permanent's card is matched by the id of the card it entered as, the card a permanent shows while it stays on the
 * battlefield.
 *
 * <p>A token is created when it enters by being created ({@link ZoneChangeCause#CREATE}); a copy of a permanent spell
 * becomes a token as it resolves but is not created (CR 608.3f). The player who creates a token is its owner
 * (CR 111.2), which is who "you created a token this turn" counts, even when the token enters under another player's
 * control.
 *
 * <p>The questions the layered pass and attack legality ask are answered from {@link TurnHistory#fold}s, so they
 * cost one look-up once the history has answered them.
 */
public final class EntryHistory {

    /** The cards each player's permanents entered as, under that player's control, oldest first. */
    private static final TurnHistory.Fold<Map<UUID, List<Card>>> ENTERED_BY_CONTROLLER = new TurnHistory.Fold<>() {
        @Override
        public Map<UUID, List<Card>> empty() {
            return new HashMap<>();
        }

        @Override
        public Map<UUID, List<Card>> copy(Map<UUID, List<Card>> answer) {
            Map<UUID, List<Card>> copy = new HashMap<>();
            answer.forEach((controllerId, cards) -> copy.put(controllerId, new ArrayList<>(cards)));
            return copy;
        }

        @Override
        public void add(Map<UUID, List<Card>> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof ZoneChangeEvent entered && entered.enteredBattlefield()) {
                answer.computeIfAbsent(entered.controllerId(), ignored -> new ArrayList<>()).add(enteredAs(entered));
            }
        }
    };

    /** The ids of the cards every permanent that entered entered as. */
    private static final TurnHistory.Fold<Set<UUID>> ENTERED_CARD_IDS = new TurnHistory.Fold<>() {
        @Override
        public Set<UUID> empty() {
            return new HashSet<>();
        }

        @Override
        public Set<UUID> copy(Set<UUID> answer) {
            return new HashSet<>(answer);
        }

        @Override
        public void add(Set<UUID> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof ZoneChangeEvent entered && entered.enteredBattlefield()) {
                answer.add(enteredAs(entered).getId());
            }
        }
    };

    /** The ids of the permanents that entered, each with the player whose control it entered under. */
    private static final TurnHistory.Fold<Map<UUID, UUID>> CONTROLLER_BY_ENTERED_PERMANENT = new TurnHistory.Fold<>() {
        @Override
        public Map<UUID, UUID> empty() {
            return new HashMap<>();
        }

        @Override
        public Map<UUID, UUID> copy(Map<UUID, UUID> answer) {
            return new HashMap<>(answer);
        }

        @Override
        public void add(Map<UUID, UUID> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof ZoneChangeEvent entered && entered.enteredBattlefield()
                    && entered.permanent() != null) {
                answer.put(entered.permanent().getId(), entered.controllerId());
            }
        }
    };

    private EntryHistory() {
    }

    /** The entries of permanents onto the battlefield, oldest first. */
    public static Stream<ZoneChangeEvent> entries(TurnHistory history) {
        return history.events(ZoneChangeEvent.class).filter(ZoneChangeEvent::enteredBattlefield);
    }

    /** The entries of permanents onto the battlefield under {@code controllerId}'s control, oldest first. */
    public static Stream<ZoneChangeEvent> entriesUnder(TurnHistory history, UUID controllerId) {
        if (controllerId == null) {
            return Stream.empty();
        }
        return entries(history).filter(entry -> controllerId.equals(entry.controllerId()));
    }

    /**
     * The card a permanent entered as: its recorded characteristics as it entered, else its card as it entered, else
     * its physical card.
     */
    public static Card enteredAs(ZoneChangeEvent entry) {
        if (entry.enteredAs() != null) {
            return entry.enteredAs();
        }
        return entry.permanent() != null ? entry.permanent().getCard() : entry.card();
    }

    /**
     * The cards the permanents that entered under each player's control entered as, oldest first, by that player.
     * Shared: never change it.
     */
    public static Map<UUID, List<Card>> cardsEnteredByController(TurnHistory history) {
        return history.fold(ENTERED_BY_CONTROLLER);
    }

    /** The cards the permanents that entered under {@code controllerId}'s control entered as, oldest first. */
    public static List<Card> cardsEnteredUnder(TurnHistory history, UUID controllerId) {
        if (controllerId == null) {
            return List.of();
        }
        return List.copyOf(cardsEnteredByController(history).getOrDefault(controllerId, List.of()));
    }

    /** The cards every permanent that entered entered as. */
    public static Stream<Card> cardsEntered(TurnHistory history) {
        return cardsEnteredByController(history).values().stream().flatMap(List::stream);
    }

    /** Whether a permanent entered as the card {@code cardId}, under any player's control. */
    public static boolean entered(TurnHistory history, UUID cardId) {
        return cardId != null && history.fold(ENTERED_CARD_IDS).contains(cardId);
    }

    /**
     * Whether {@code permanent} entered, under any player's control. It is the same permanent whatever it became a copy
     * of since (CR 707.4), so its current card doesn't matter.
     */
    public static boolean permanentEntered(TurnHistory history, Permanent permanent) {
        return history.fold(CONTROLLER_BY_ENTERED_PERMANENT).containsKey(permanent.getId())
                || entered(history, permanent.getCard().getId())
                || entered(history, permanent.getOriginalCard().getId());
    }

    /** Whether {@code permanent} entered under {@code controllerId}'s control ({@link #permanentEntered}). */
    public static boolean permanentEnteredUnder(TurnHistory history, Permanent permanent, UUID controllerId) {
        return controllerId != null
                && (controllerId.equals(history.fold(CONTROLLER_BY_ENTERED_PERMANENT).get(permanent.getId()))
                || enteredUnder(history, permanent.getCard().getId(), controllerId)
                || enteredUnder(history, permanent.getOriginalCard().getId(), controllerId));
    }

    /** Whether a permanent entered as the card {@code cardId} under {@code controllerId}'s control. */
    public static boolean enteredUnder(TurnHistory history, UUID cardId, UUID controllerId) {
        return cardId != null && controllerId != null && entered(history, cardId)
                && cardsEnteredByController(history).getOrDefault(controllerId, List.of()).stream()
                .anyMatch(card -> card.getId().equals(cardId));
    }

    /** Whether a permanent entered face down under {@code controllerId}'s control. */
    public static boolean faceDownEnteredUnder(TurnHistory history, UUID controllerId) {
        return entriesUnder(history, controllerId).anyMatch(EntryHistory::enteredFaceDown);
    }

    /** Whether a face-down creature entered under {@code controllerId}'s control. */
    public static boolean faceDownCreatureEnteredUnder(TurnHistory history, UUID controllerId) {
        return entriesUnder(history, controllerId).anyMatch(EntryHistory::enteredAsFaceDownCreature);
    }

    /** Whether the permanent of {@code entry} entered face down. */
    public static boolean enteredFaceDown(ZoneChangeEvent entry) {
        return entry.permanent() != null && entry.permanent().isFaceDown();
    }

    /** Whether the permanent of {@code entry} entered as a face-down creature. */
    public static boolean enteredAsFaceDownCreature(ZoneChangeEvent entry) {
        Permanent permanent = entry.permanent();
        return permanent != null && permanent.isFaceDown()
                && permanent.getFaceDownCardTypes().contains(CardType.CREATURE);
    }

    /** The entries of created tokens (CR 111.1), oldest first. */
    public static Stream<ZoneChangeEvent> tokensCreated(TurnHistory history) {
        return entries(history).filter(entry -> entry.cause() == ZoneChangeCause.CREATE);
    }

    /** The entries of the tokens {@code playerId} created, its owner (CR 111.2), oldest first. */
    public static Stream<ZoneChangeEvent> tokensCreatedBy(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return Stream.empty();
        }
        return tokensCreated(history).filter(entry -> playerId.equals(entry.ownerId()));
    }

    /** How many tokens {@code playerId} created whose card as they entered matches {@code filter}. */
    public static int countTokensCreatedBy(TurnHistory history, UUID playerId, Predicate<Card> filter) {
        return (int) tokensCreatedBy(history, playerId).map(EntryHistory::enteredAs).filter(filter).count();
    }

    /** How many tokens {@code playerId} created. */
    public static int countTokensCreatedBy(TurnHistory history, UUID playerId) {
        return countTokensCreatedBy(history, playerId, card -> true);
    }

    /** Whether {@code playerId} created a token. */
    public static boolean createdToken(TurnHistory history, UUID playerId) {
        return tokensCreatedBy(history, playerId).findAny().isPresent();
    }

    /** How many Treasure tokens {@code playerId} created. */
    public static int countTreasuresCreatedBy(TurnHistory history, UUID playerId) {
        return countTokensCreatedBy(history, playerId, card -> card.getSubtypes().contains(CardSubtype.TREASURE));
    }
}
