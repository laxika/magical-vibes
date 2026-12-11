package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * One event in which several token creations put their tokens onto the battlefield together: an effect that has
 * several players create tokens ("each player creates …"), or the creations of one simultaneous event (The Pit's
 * Angels and Demons). Opened and closed by {@link GameData#beginSimultaneousTokenEntry} and
 * {@link GameData#endSimultaneousTokenEntry} around one synchronous run of the engine.
 *
 * <p>While it is open, each creation places its tokens with every token placed before it in the event hidden, as
 * members of one batch, and with the "enter tapped" types the event's first placement saw (CR 614.12); and the
 * tokens' entry notifications wait here, so every permanent on the battlefield, the newcomers included, is checked
 * for enters abilities once all of the event's tokens are on the battlefield (CR 603.6a).
 */
public final class SimultaneousTokenEntry {

    private final List<Runnable> entryNotifications = new ArrayList<>();
    private final List<Permanent> entered = new ArrayList<>();
    private Set<CardType> enterTappedTypes;
    private int depth;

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

    /** Holds a creation's entry notifications until the event's last token is on the battlefield. */
    public void deferEntryNotifications(Runnable notifications) {
        entryNotifications.add(notifications);
    }

    void open() {
        depth++;
    }

    /** Closes one scope; returns whether that was the outermost, which ends the event. */
    boolean close() {
        return --depth == 0;
    }

    List<Runnable> entryNotifications() {
        return entryNotifications;
    }
}
