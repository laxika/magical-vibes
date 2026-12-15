package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.rules.CounterChangeEvent.Kind;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * The counters a {@link TurnHistory} records being put on and removed from permanents: who put counters on what
 * ({@link Kind#PUT}), a permanent entering with counters among them (CR 122.6), and the counter events the abilities
 * trigger on, which also say which placement was a permanent's first this turn; and the energy counters players paid
 * or lost (CR 107.14).
 *
 * <p>The questions the layered pass asks ("a permanent you put a +1/+1 counter on this turn") are answered from
 * {@link TurnHistory#fold}s, so they cost one look-up once the history has answered them.
 */
public final class CounterHistory {

    /** The permanents +1/+1 counters were put on ({@link Kind#PLUS_ONE_ON_CONTROLLED_PERMANENT}). */
    private static final TurnHistory.Fold<Set<UUID>> PLUS_ONE_RECEIVERS = new TurnHistory.Fold<>() {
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
            if (entry.event() instanceof CounterChangeEvent event
                    && event.kind() == Kind.PLUS_ONE_ON_CONTROLLED_PERMANENT && event.permanent() != null) {
                answer.add(event.permanent().getId());
            }
        }
    };

    /** The permanents each player put +1/+1 counters on, by that player. */
    private static final TurnHistory.Fold<Map<UUID, Set<UUID>>> PLUS_ONE_BY_PLACER = new TurnHistory.Fold<>() {
        @Override
        public Map<UUID, Set<UUID>> empty() {
            return new HashMap<>();
        }

        @Override
        public Map<UUID, Set<UUID>> copy(Map<UUID, Set<UUID>> answer) {
            Map<UUID, Set<UUID>> copy = new HashMap<>();
            answer.forEach((playerId, permanentIds) -> copy.put(playerId, new HashSet<>(permanentIds)));
            return copy;
        }

        @Override
        public void add(Map<UUID, Set<UUID>> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof CounterChangeEvent event && putPlusOneCounters(event)) {
                answer.computeIfAbsent(event.playerId(), ignored -> new HashSet<>()).add(event.permanent().getId());
            }
        }
    };

    private CounterHistory() {
    }

    /** The counter events of {@code kind}, oldest first. */
    public static Stream<CounterChangeEvent> events(TurnHistory history, Kind kind) {
        return history.events(CounterChangeEvent.class).filter(event -> event.kind() == kind);
    }

    /** The placements of counters ({@link Kind#PUT}), oldest first. */
    public static Stream<CounterChangeEvent> placements(TurnHistory history) {
        return events(history, Kind.PUT).filter(put -> put.permanent() != null && put.playerId() != null);
    }

    /** Whether {@code playerId} put counters on a permanent that was a creature then. */
    public static boolean putCountersOnCreature(TurnHistory history, UUID playerId) {
        return playerId != null && placements(history)
                .anyMatch(put -> put.creature() && playerId.equals(put.playerId()));
    }

    /** Whether {@code playerId} put +1/+1 counters on a permanent that was a creature then. */
    public static boolean putPlusOneCountersOnCreature(TurnHistory history, UUID playerId) {
        return playerId != null && placements(history)
                .anyMatch(put -> put.creature() && put.counterType() == CounterType.PLUS_ONE_PLUS_ONE
                        && playerId.equals(put.playerId()));
    }

    /** Whether {@code playerId} put counters on the permanent {@code permanentId}. */
    public static boolean putCountersOn(TurnHistory history, UUID playerId, UUID permanentId) {
        return playerId != null && permanentId != null && placements(history)
                .anyMatch(put -> playerId.equals(put.playerId()) && permanentId.equals(put.permanent().getId()));
    }

    /** Whether counters were put on the permanent {@code permanentId} by any player ({@link Kind#SELF_PLACED}). */
    public static boolean countersPutOn(TurnHistory history, UUID permanentId) {
        return permanentId != null && events(history, Kind.SELF_PLACED)
                .anyMatch(event -> event.permanent() != null && permanentId.equals(event.permanent().getId()));
    }

    /**
     * Whether counters were put on the creature {@code creatureId} while a player controlled it
     * ({@link Kind#ON_CONTROLLED_CREATURE}).
     */
    public static boolean countersPutOnControlledCreature(TurnHistory history, UUID creatureId) {
        return creatureId != null && events(history, Kind.ON_CONTROLLED_CREATURE)
                .anyMatch(event -> event.permanent() != null && creatureId.equals(event.permanent().getId()));
    }

    /** Whether +1/+1 counters were put on the permanent {@code permanentId}, by any player. */
    public static boolean plusOneCountersPutOn(TurnHistory history, UUID permanentId) {
        return permanentId != null && history.fold(PLUS_ONE_RECEIVERS).contains(permanentId);
    }

    /** Whether {@code playerId} put +1/+1 counters on the permanent {@code permanentId}. */
    public static boolean putPlusOneCountersOn(TurnHistory history, UUID playerId, UUID permanentId) {
        return playerId != null && permanentId != null
                && history.fold(PLUS_ONE_BY_PLACER).getOrDefault(playerId, Set.of()).contains(permanentId);
    }

    /** Whether +1/+1 counters were put on a permanent {@code controllerId} controlled, by any player. */
    public static boolean plusOneCountersPutOnPermanentOf(TurnHistory history, UUID controllerId) {
        return controllerId != null && events(history, Kind.PLUS_ONE_ON_CONTROLLED_PERMANENT)
                .anyMatch(event -> controllerId.equals(event.controllerId()));
    }

    /**
     * How many +1/+1 counters {@code playerId} put on creatures they controlled
     * ({@link Kind#GRAVEYARD_PLUS_ONE_ON_CREATURE}, emitted for every such placement).
     */
    public static int plusOneCountersPutOnOwnCreatures(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return 0;
        }
        return events(history, Kind.GRAVEYARD_PLUS_ONE_ON_CREATURE)
                .filter(event -> playerId.equals(event.controllerId()) && playerId.equals(event.playerId()))
                .mapToInt(CounterChangeEvent::amount)
                .sum();
    }

    /** Whether oil counters were removed from a permanent {@code controllerId} controlled. */
    public static boolean oilCountersRemovedFromPermanentOf(TurnHistory history, UUID controllerId) {
        return controllerId != null && events(history, Kind.REMOVED)
                .anyMatch(event -> controllerId.equals(event.controllerId())
                        && event.removedCount(CounterType.OIL) > 0);
    }

    /** How many energy counters {@code playerId} paid or lost ({@link Kind#ENERGY_PAID_OR_LOST}). */
    public static int energyPaidOrLost(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return 0;
        }
        return events(history, Kind.ENERGY_PAID_OR_LOST)
                .filter(event -> playerId.equals(event.playerId()))
                .mapToInt(CounterChangeEvent::amount)
                .sum();
    }

    /** Whether {@code event} records a player putting +1/+1 counters on a permanent. */
    private static boolean putPlusOneCounters(CounterChangeEvent event) {
        if (event.permanent() == null || event.playerId() == null) {
            return false;
        }
        return switch (event.kind()) {
            case PUT -> event.counterType() == CounterType.PLUS_ONE_PLUS_ONE;
            case PLUS_ONE_ON_CONTROLLED_PERMANENT -> event.amount() > 0;
            default -> false;
        };
    }
}
