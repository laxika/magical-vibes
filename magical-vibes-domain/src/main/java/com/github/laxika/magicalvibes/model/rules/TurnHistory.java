package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.InCopies;
import com.github.laxika.magicalvibes.model.StateCopier;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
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
 *
 * <p>Questions asked often (by the layered pass, the land-play budget) read a {@link Fold}: its result is computed
 * once for a drained history and kept on that history, so asking again, or asking after a few more events, folds
 * only the events added since. A view's pending entries are folded on top of its drained history's kept result and
 * are never kept themselves.
 */
@InCopies(value = InCopies.Treatment.SHARED, why = "A persistent list: adding to it makes another one.")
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

    /**
     * A question over the entries of a history whose answer is built one entry at a time, oldest first: the answers
     * {@link #fold} keeps are shared, so {@link #add} only ever changes the copy {@link #copy} made.
     *
     * @param <A> the answer
     */
    public interface Fold<A> {

        /** The answer for a history with nothing recorded. */
        A empty();

        /** A copy of {@code answer} that {@link #add} may change without changing {@code answer}. */
        A copy(A answer);

        /** Adds {@code entry}, the next entry oldest first, to {@code answer}. */
        void add(A answer, Entry entry);
    }

    /** A history with nothing recorded. */
    public static final TurnHistory EMPTY = new TurnHistory(null, null, 0, Set.of(), false);

    private final Entry head;
    private final TurnHistory tail;
    private final int size;
    /** The players whose part of the turn has ended ({@link #withoutActivePlayer}); shared down the list. */
    private final Set<UUID> endedActivePlayers;
    /** Whether this node is a view's pending entry ({@link #withPending}), whose fold results are never kept. */
    private final boolean pendingView;
    /** The fold results kept on this node, by fold; replaced, never changed, so readers on any thread see a whole map. */
    private volatile Map<Fold<?>, Object> folded = Map.of();

    private TurnHistory(Entry head, TurnHistory tail, int size, Set<UUID> endedActivePlayers, boolean pendingView) {
        this.head = head;
        this.tail = tail;
        this.size = size;
        this.endedActivePlayers = endedActivePlayers;
        this.pendingView = pendingView;
    }

    /** This history with {@code event}, recorded while {@code activePlayerId} was active, added as its newest entry. */
    public TurnHistory append(RulesEvent event, UUID activePlayerId) {
        return new TurnHistory(new Entry(StateCopier.copyOf(event), activePlayerId), this, size + 1, endedActivePlayers,
                false);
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
                            history.size + 1, endedActivePlayers, true);
                }
            }
        }
        return history;
    }

    /**
     * Whether {@code batch} is part of this turn's history: stamped with this turn and not with a player whose part
     * of the turn has ended. A batch stamped with no active player (before the first turn) has no part to end.
     */
    private boolean belongs(RulesEventBatch batch, long turnSerial) {
        UUID activePlayerId = batch.stamp().activePlayerId();
        return batch.stamp().turnSerial() == turnSerial
                && (activePlayerId == null || !endedActivePlayers.contains(activePlayerId));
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
        TurnHistory history = new TurnHistory(null, null, 0, ended, false);
        for (Entry entry : this) {
            if (!activePlayerId.equals(entry.activePlayerId())) {
                history = new TurnHistory(entry, history, history.size + 1, ended, false);
            }
        }
        return history;
    }

    /**
     * This history followed by the entries {@code newer} recorded after {@code base}, oldest first: {@code base} is a
     * history {@code newer} was built on ({@link #append}, {@link #appendDrained}, {@link #withPending}), or
     * {@link #EMPTY} for all of {@code newer}. The entries are taken as they are, not copied again, and a pending
     * view's entries stay a view's, so a fold never keeps an answer that holds them.
     */
    public TurnHistory followedBy(TurnHistory newer, TurnHistory base) {
        Deque<TurnHistory> added = new ArrayDeque<>();
        for (TurnHistory node = newer; node != base && node.size > 0; node = node.tail) {
            added.push(node);
        }
        TurnHistory history = this;
        for (TurnHistory node : added) {
            history = new TurnHistory(node.head, history, history.size + 1, endedActivePlayers, node.pendingView);
        }
        return history;
    }

    /**
     * This history to keep after its turn, with a view's pending entries ({@link #withPending}) copied like drained ones:
     * the events of a turn's end that were not drained before it ended still happened in it.
     */
    public TurnHistory settled() {
        Deque<Entry> pending = new ArrayDeque<>();
        TurnHistory node = this;
        while (node.pendingView) {
            pending.push(node.head);
            node = node.tail;
        }
        TurnHistory history = node;
        for (Entry entry : pending) {
            history = history.append(entry.event(), entry.activePlayerId());
        }
        return history;
    }

    /**
     * The answer of {@code fold} for this history. A drained history keeps it, so the next question folds only the
     * entries appended since the newest history that has one; a view folds its pending entries on top of its drained
     * history's answer. The answer is shared: never change it.
     */
    @SuppressWarnings("unchecked")
    public <A> A fold(Fold<A> fold) {
        Object kept = folded.get(fold);
        if (kept != null) {
            return (A) kept;
        }
        Deque<Entry> unfolded = new ArrayDeque<>();
        TurnHistory node = this;
        while (node.pendingView) {
            unfolded.push(node.head);
            node = node.tail;
        }
        A base = null;
        if (node != this) {
            // A view starts from its drained history's answer, which that history keeps for the next view.
            base = node.fold(fold);
        } else {
            while (node.size > 0) {
                Object nodeKept = node.folded.get(fold);
                if (nodeKept != null) {
                    base = (A) nodeKept;
                    break;
                }
                unfolded.push(node.head);
                node = node.tail;
            }
        }
        A answer = base == null ? fold.empty() : fold.copy(base);
        for (Entry entry : unfolded) {
            fold.add(answer, entry);
        }
        if (!pendingView) {
            Map<Fold<?>, Object> next = new IdentityHashMap<>(folded);
            next.put(fold, answer);
            folded = next;
        }
        return answer;
    }

    /** The players whose part of the turn has ended ({@link #withoutActivePlayer}). */
    public Set<UUID> endedActivePlayers() {
        return endedActivePlayers;
    }

    /** The newest entry, or {@code null} when nothing is recorded. */
    public Entry newest() {
        return head;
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
