package com.github.laxika.magicalvibes.model.replacement;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * An instruction to draw {@code amount} cards while the effects that refer to the number of cards drawn may modify it,
 * before any of its draws is considered (CR 121.2a): Quantum Riddler's extra card, Alms Collector's one card for each
 * player, which leaves nothing of it.
 *
 * @param appliedKeys the effects that already applied to it or to the event it is part of (CR 614.5)
 */
public record DrawInstructionEvent(UUID playerId, int amount, Set<String> appliedKeys) implements ReplacementEvent {

    public DrawInstructionEvent {
        appliedKeys = Set.copyOf(appliedKeys);
    }

    @Override
    public UUID chooserId() {
        return playerId;
    }

    public DrawInstructionEvent withAmount(int newAmount) {
        return new DrawInstructionEvent(playerId, newAmount, appliedKeys);
    }

    @Override
    public DrawInstructionEvent withApplied(String key) {
        Set<String> keys = new HashSet<>(appliedKeys);
        keys.add(key);
        return new DrawInstructionEvent(playerId, amount, keys);
    }

    @Override
    public DrawInstructionEvent withoutAppliedKeys() {
        return new DrawInstructionEvent(playerId, amount, Set.of());
    }
}
