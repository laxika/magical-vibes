package com.github.laxika.magicalvibes.model.rules;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The rules events of the current turn, kept so that "this turn" questions (did you sacrifice a permanent this
 * turn, how many creatures died this turn) are answered from what happened instead of from a field per question.
 *
 * <p>An immutable, persistent list, newest entry first: {@link #append} is O(1) and returns a new history that
 * shares this one, so every copy of the game (simulation copies, the turn-start snapshot) holds the same history
 * by reference and nothing is ever mutated after it is appended, which makes it safe to read from AI simulation
 * threads. Each entry is the event as it was drained, deep-copied so it never aliases a live permanent or stack
 * entry, and the player who was active when its batch closed.
 *
 * <p>{@code GameData} owns the game's history: it appends each drained batch of the current turn
 * ({@link #appendDrained}), starts an empty one as each turn's records begin, and queries read a view that also
 * holds the batches not yet drained ({@link #withPending}). Under sequential phases a player's cleanup step ends the
 * part recorded while that player was active ({@link #withoutActivePlayer}): those entries go, and later batches
 * stamped with that player are not taken in either.
 */
public final class TurnHistory implements Iterable<TurnHistory.Entry> {

    /**
     * One recorded event.
     *
     * @param event          the event
     * @param activePlayerId the active player when its batch closed, or {@code null}
     */
    public record Entry(RulesEvent event, UUID activePlayerId) {

        public Entry {
            Objects.requireNonNull(event, "event");
        }
    }

    /** A history with nothing recorded. */
    public static final TurnHistory EMPTY = new TurnHistory(null, null, 0, Set.of());

    private final Entry head;
    private final TurnHistory tail;
    private final int size;
    /** The players whose part of the turn has ended ({@link #withoutActivePlayer}); shared down the list. */
    private final Set<UUID> endedActivePlayers;

    private TurnHistory(Entry head, TurnHistory tail, int size, Set<UUID> endedActivePlayers) {
        this.head = head;
        this.tail = tail;
        this.size = size;
        this.endedActivePlayers = endedActivePlayers;
    }

    /** This history with {@code event}, recorded while {@code activePlayerId} was active, added as its newest entry. */
    public TurnHistory append(RulesEvent event, UUID activePlayerId) {
        return new TurnHistory(new Entry(event.deepCopy(), activePlayerId), this, size + 1, endedActivePlayers);
    }

    /**
     * This history with the events of {@code batches}, oldest first, that belong to turn {@code turnSerial}
     * ({@link TurnStamp#turnSerial}): a batch closed before this turn's records began is not part of it.
     */
    public TurnHistory appendDrained(List<RulesEventBatch> batches, long turnSerial) {
        TurnHistory history = this;
        for (RulesEventBatch batch : batches) {
            if (belongs(batch, turnSerial)) {
                for (RulesEvent event : batch.events()) {
                    history = history.append(event, batch.stamp().activePlayerId());
                }
            }
        }
        return history;
    }

    /**
     * A view of this history with the events of {@code pending}, the batches not drained yet, that belong to turn
     * {@code turnSerial}, so a question asked halfway through an occurrence sees what it has already done. Its
     * new entries are the live events, not copies: the view is for one query and is never kept.
     */
    public TurnHistory withPending(List<RulesEventBatch> pending, long turnSerial) {
        TurnHistory history = this;
        for (RulesEventBatch batch : pending) {
            if (belongs(batch, turnSerial)) {
                for (RulesEvent event : batch.events()) {
                    history = new TurnHistory(new Entry(event, batch.stamp().activePlayerId()), history,
                            history.size + 1, endedActivePlayers);
                }
            }
        }
        return history;
    }

    private boolean belongs(RulesEventBatch batch, long turnSerial) {
        return batch.stamp().turnSerial() == turnSerial
                && !endedActivePlayers.contains(batch.stamp().activePlayerId());
    }

    /**
     * This history without the entries recorded while {@code activePlayerId} was active, and taking in no later
     * batch stamped with that player: that player's part of the turn has ended (their cleanup step under sequential
     * phases).
     */
    public TurnHistory withoutActivePlayer(UUID activePlayerId) {
        if (activePlayerId == null) {
            return this;
        }
        Set<UUID> ended = Stream.concat(endedActivePlayers.stream(), Stream.of(activePlayerId))
                .collect(Collectors.toUnmodifiableSet());
        TurnHistory history = new TurnHistory(null, null, 0, ended);
        for (Entry entry : this) {
            if (!activePlayerId.equals(entry.activePlayerId())) {
                history = new TurnHistory(entry, history, history.size + 1, ended);
            }
        }
        return history;
    }

    /** How many events are recorded. */
    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** The entries, oldest first. */
    public Stream<Entry> entries() {
        return Arrays.stream(oldestFirst());
    }

    /** The events, oldest first. */
    public Stream<RulesEvent> events() {
        return entries().map(Entry::event);
    }

    /** The events of type {@code type}, oldest first. */
    public <T extends RulesEvent> Stream<T> events(Class<T> type) {
        return events().filter(type::isInstance).map(type::cast);
    }

    /** The entries, oldest first. */
    @Override
    public Iterator<Entry> iterator() {
        return Arrays.asList(oldestFirst()).iterator();
    }

    private Entry[] oldestFirst() {
        Entry[] entries = new Entry[size];
        TurnHistory node = this;
        for (int i = size - 1; i >= 0; i--) {
            entries[i] = node.head;
            node = node.tail;
        }
        return entries;
    }
}
