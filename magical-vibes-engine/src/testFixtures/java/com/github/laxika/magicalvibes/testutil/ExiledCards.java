package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Puts cards into exile with a counter on them for a test, and reads which exiled cards have one. */
public final class ExiledCards {

    private ExiledCards() {
    }

    /** Exiles {@code card}, owned by {@code ownerId}, with a counter of {@code kind} on it. */
    public static void addWithCounter(GameData gd, UUID ownerId, Card card, CounterType kind) {
        gd.addToExile(ownerId, card);
        gd.addExiledCardCounters(card.getId(), kind, 1);
    }

    /**
     * Exiles {@code card} with a fetch counter on it, by an ability of {@code exilerId} from {@code sourcePermanentId}
     * ({@code null} for no source).
     */
    public static void addWithFetchCounter(GameData gd, UUID ownerId, Card card, UUID sourcePermanentId,
                                           UUID exilerId) {
        gd.addToExile(ownerId, card, sourcePermanentId, false, exilerId);
        gd.addExiledCardCounters(card.getId(), CounterType.FETCH, 1);
    }

    /** The exiled cards with a counter of {@code kind}, each with how many it has. */
    public static Map<UUID, Integer> withCounter(GameData gd, CounterType kind) {
        Map<UUID, Integer> withKind = new LinkedHashMap<>();
        gd.exiledCardCounters.forEach((cardId, counters) -> {
            Integer count = counters.get(kind);
            if (count != null && count > 0) {
                withKind.put(cardId, count);
            }
        });
        return withKind;
    }
}
