package com.github.laxika.magicalvibes.model.replacement;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * One card {@code playerId} is about to draw while replacement effects such as Thought Reflection's "draw two cards
 * instead" may replace it, in the order the player chooses (CR 616.1). An effect that applies does what it does
 * instead, other draws included, and the event is over: it never happens (CR 614.6).
 *
 * @param appliedKeys  the effects that already applied to this draw or to the event it is part of (it may be a draw an
 *                     effect made instead of another): they don't apply again (CR 614.5)
 * @param declinedKeys the optional effects the player declined for it, which had their one opportunity too
 * @param replaced     whether an effect replaced it, so no card is drawn by it
 */
public record DrawEvent(UUID playerId, Set<String> appliedKeys, Set<String> declinedKeys, boolean replaced)
        implements ReplacementEvent {

    public DrawEvent {
        appliedKeys = Set.copyOf(appliedKeys);
        declinedKeys = Set.copyOf(declinedKeys);
    }

    /** A draw of an event {@code appliedKeys} already modified. */
    public static DrawEvent of(UUID playerId, Set<String> appliedKeys) {
        return new DrawEvent(playerId, appliedKeys, Set.of(), false);
    }

    @Override
    public UUID chooserId() {
        return playerId;
    }

    @Override
    public int amount() {
        return 1;
    }

    @Override
    public DrawEvent withApplied(String key) {
        return new DrawEvent(playerId, with(appliedKeys, key), declinedKeys, replaced);
    }

    @Override
    public DrawEvent withoutAppliedKeys() {
        return new DrawEvent(playerId, Set.of(), declinedKeys, replaced);
    }

    /** This draw going on after the player declined the effect {@code key}, which was offered as it would apply. */
    public DrawEvent declining(String key) {
        DrawEvent before = withoutApplied(key);
        return new DrawEvent(playerId, before.appliedKeys, with(declinedKeys, key), replaced);
    }

    /** This draw before the effect {@code key} applied to it. */
    public DrawEvent withoutApplied(String key) {
        Set<String> keys = new HashSet<>(appliedKeys);
        keys.remove(key);
        return new DrawEvent(playerId, keys, declinedKeys, replaced);
    }

    public DrawEvent asReplaced() {
        return new DrawEvent(playerId, appliedKeys, declinedKeys, true);
    }

    /** Every effect that had its opportunity, applied or declined: none applies to a draw made instead of this one. */
    public Set<String> spentKeys() {
        Set<String> keys = new HashSet<>(appliedKeys);
        keys.addAll(declinedKeys);
        return Set.copyOf(keys);
    }

    /** Whether the effect {@code key} had its opportunity. */
    public boolean spent(String key) {
        return appliedKeys.contains(key) || declinedKeys.contains(key);
    }

    private static Set<String> with(Set<String> keys, String key) {
        Set<String> all = new HashSet<>(keys);
        all.add(key);
        return all;
    }
}
