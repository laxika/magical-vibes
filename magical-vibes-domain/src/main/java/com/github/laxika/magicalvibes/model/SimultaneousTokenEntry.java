package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * One event in which several token creations put their tokens onto the battlefield together: an effect that has
 * several players create tokens ("each player creates …"), or the creations of one simultaneous event (The Pit's
 * Angels and Demons). Opened and closed by {@link GameData#beginSimultaneousTokenEntry} and
 * {@link GameData#endSimultaneousTokenEntry}.
 *
 * <p>While it is open, each creation places its tokens with every token placed before it in the event hidden, as
 * members of one batch, and with the "enter tapped" types the event's first placement saw (CR 614.12); and the
 * tokens' entry notifications wait here, so every permanent on the battlefield, the newcomers included, is checked
 * for enters abilities once all of the event's tokens are on the battlefield (CR 603.6a).
 *
 * <p>A creation of the event may stop for a player's answer (a replacement order, a first-token-creation offer, an
 * Aura's host). The event then stays open across the answer, held by the step of the resolution that paused
 * ({@link #pausedIn}): the creations that go on after the answer join it, and it ends once that step is over.
 */
public final class SimultaneousTokenEntry {

    private final List<Consumer<GameData>> entryNotifications = new ArrayList<>();
    private final List<Permanent> entered = new ArrayList<>();
    private Set<CardType> enterTappedTypes;
    private int depth;
    private StackEntry pausedIn;
    private int pausedEvent;

    /** The tokens the event has placed so far, in order: a creation adds the ones it places. */
    public List<Permanent> entered() {
        return entered;
    }

    /**
     * The types of permanent that enter tapped for the whole event: those {@code snapshot} reports for its first
     * placement, before any of the event's tokens is on the battlefield.
     */
    public Set<CardType> enterTappedTypes(Supplier<Set<CardType>> snapshot) {
        if (enterTappedTypes == null) {
            enterTappedTypes = EnumSet.noneOf(CardType.class);
            enterTappedTypes.addAll(snapshot.get());
        }
        return enterTappedTypes;
    }

    /**
     * Holds a creation's entry notifications until the event's last token is on the battlefield. They are given the
     * game the event ends in, so they must not hold on to another one.
     */
    public void deferEntryNotifications(Consumer<GameData> notifications) {
        entryNotifications.add(notifications);
    }

    void open() {
        depth++;
    }

    /** Closes one scope; returns whether that was the outermost. */
    boolean close() {
        return --depth == 0;
    }

    /** Keeps the event open past its outermost scope, for the step of {@code entry} resolving as event {@code event}. */
    void pause(StackEntry entry, int event) {
        if (pausedIn == null) {
            pausedIn = entry;
            pausedEvent = event;
        }
    }

    /** Whether no scope is open but a paused step of a resolution keeps the event open. */
    boolean isPaused() {
        return depth == 0 && pausedIn != null;
    }

    /** Whether the step of {@code entry} that paused the event resolves as event {@code event}. */
    boolean pausedIn(StackEntry entry, int event) {
        return pausedIn == entry && pausedEvent == event;
    }

    StackEntry pausedIn() {
        return pausedIn;
    }

    List<Consumer<GameData>> entryNotifications() {
        return entryNotifications;
    }

    /**
     * A copy for a simulated game: its tokens are {@code permanents}' copies of them, and the paused step is
     * {@code entries}' copy of it.
     */
    SimultaneousTokenEntry copy(UnaryOperator<Permanent> permanents, UnaryOperator<StackEntry> entries) {
        SimultaneousTokenEntry copy = new SimultaneousTokenEntry();
        copy.entryNotifications.addAll(entryNotifications);
        entered.stream().map(permanents).forEach(copy.entered::add);
        copy.enterTappedTypes = enterTappedTypes == null ? null : EnumSet.copyOf(enterTappedTypes);
        copy.depth = depth;
        copy.pausedIn = pausedIn == null ? null : entries.apply(pausedIn);
        copy.pausedEvent = pausedEvent;
        return copy;
    }
}
