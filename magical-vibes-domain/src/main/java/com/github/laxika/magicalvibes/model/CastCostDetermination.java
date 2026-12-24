package com.github.laxika.magicalvibes.model;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The cost changes worked out for one cast ({@link GameData#castCostDetermination}). While the cast determines its total
 * cost each change is read from the game and kept here. Once the cast stops for its caster to activate mana abilities
 * the changes are locked in ({@link #lock()}): the cast made again reads them from here, whatever those abilities
 * changed (CR 601.2f, 601.2g). A change that wasn't asked for before the lock is read from the game.
 */
@InCopies(InCopies.Treatment.COPIED)
public final class CastCostDetermination {

    private final UUID castCardId;
    @InCopies(value = InCopies.Treatment.ELEMENTS_SHARED, why = "What a cost was determined as never changes.")
    private final Map<List<Object>, Object> changes = new HashMap<>();
    private final boolean locked;

    /** The cost changes of a cast of the card {@code castCardId}, none worked out yet. */
    public CastCostDetermination(UUID castCardId) {
        this(castCardId, false);
    }

    private CastCostDetermination(UUID castCardId, boolean locked) {
        this.castCardId = castCardId;
        this.locked = locked;
    }

    /** These changes, locked in; an unlocked determination isn't changed. */
    public CastCostDetermination lock() {
        if (locked) {
            return this;
        }
        CastCostDetermination determined = new CastCostDetermination(castCardId, true);
        determined.changes.putAll(changes);
        return determined;
    }

    public boolean isLocked() {
        return locked;
    }

    /** Whether these are the locked-in changes of a cast of the card {@code cardId}. */
    public boolean isLockedFor(UUID cardId) {
        return locked && Objects.equals(castCardId, cardId);
    }

    /**
     * The cost change named by {@code key}: the locked-in one, or what {@code current} reads from the game. It must not
     * be null nor hold an object the game changes.
     */
    @SuppressWarnings("unchecked")
    public <T> T determine(Supplier<T> current, Object... key) {
        List<Object> name = Arrays.asList(key);
        if (locked && changes.containsKey(name)) {
            return (T) changes.get(name);
        }
        T change = current.get();
        if (!locked) {
            changes.put(name, change);
        }
        return change;
    }
}
