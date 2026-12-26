package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.DepartureIntent;

import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Internal resolution step: the permanents an effect already chose (a player's pick, a random pick, the rest of
 * what was kept) leave the battlefield together as one event. A handler or choice completion that has changed the
 * game before the removal (put counters, flipped coins, picked at random) inserts it as the next step of its stack
 * entry, so the removal is a step of its own and can end on its CR 616.1 questions before anything leaves. Never
 * put on a card.
 *
 * @param intents the departures, all performed as one batch
 * @param settled what becomes of each permanent whose CR 616.1 question was answered before this step, by permanent id;
 *                it isn't asked again
 */
public record DepartPermanentsEffect(List<DepartureIntent> intents, Map<UUID, MoveOutcome> settled)
        implements CardEffect {

    public DepartPermanentsEffect {
        intents = List.copyOf(Objects.requireNonNull(intents, "intents"));
        settled = Collections.unmodifiableMap(new LinkedHashMap<>(settled));
    }

    /** Departures nothing was asked about yet. */
    public DepartPermanentsEffect(List<DepartureIntent> intents) {
        this(intents, Map.of());
    }
}
