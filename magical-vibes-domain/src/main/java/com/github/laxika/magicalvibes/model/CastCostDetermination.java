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
public final class CastCostDetermination {

    private final UUID castCardId;
    private final Map<List<Object>, Object> changes;
    private final boolean locked;

    /** The cost changes of a cast of the card {@code castCardId}, none worked out yet. */
    public CastCostDetermination(UUID castCardId) {
        this(castCardId, new HashMap<>(), false);
    }

    private CastCostDetermination(UUID castCardId, Map<List<Object>, Object> changes, boolean locked) {
        this.castCardId = castCardId;
        this.changes = changes;
        this.locked = locked;
    }

    /** These changes, locked in; an unlocked determination isn't changed. */
    public CastCostDetermination lock() {
        return locked ? this : new CastCostDetermination(castCardId, Map.copyOf(changes), true);
    }

    /** These changes for a simulation copy of the game: locked-in changes are shared, as nothing changes them. */
    public CastCostDetermination copy() {
        return locked ? this : new CastCostDetermination(castCardId, new HashMap<>(changes), false);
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
