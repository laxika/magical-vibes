package com.github.laxika.magicalvibes.model.planar;

import com.github.laxika.magicalvibes.model.InCopies;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StateCopier;
import lombok.Getter;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A face-up command-zone object; its identity lasts until it turns face down. */
@Getter
@InCopies(InCopies.Treatment.COPIED)
public final class PlanarObject {
    private final UUID id;
    private final Card card;
    private final long timestamp;
    private final Map<CounterType, Integer> counters = new EnumMap<>(CounterType.class);
    /** The last mode chosen by each player for a face-up plane. */
    private final Map<UUID, String> chosenModeByPlayer = new HashMap<>();

    public PlanarObject(Card card, long timestamp) {
        this(UUID.randomUUID(), card, timestamp);
    }

    private PlanarObject(UUID id, Card card, long timestamp) {
        this.id = id;
        this.card = card;
        this.timestamp = timestamp;
        card.freeze();
    }

    /** This object as it is now, which later changes don't reach. */
    public PlanarObject copy() {
        return StateCopier.copyOf(this);
    }
}
