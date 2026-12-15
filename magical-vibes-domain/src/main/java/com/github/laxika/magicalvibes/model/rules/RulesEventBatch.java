package com.github.laxika.magicalvibes.model.rules;

import java.util.List;
import java.util.Objects;

/**
 * The rules events of one occurrence, such as every permanent a wrath destroys or every card one mill
 * moves. "One or more" triggers and abilities that trigger once per occurrence read a batch (CR 603.2c).
 *
 * @param id     identifies the batch within its game, in emission order
 * @param events the events, in the order they happened; never empty
 * @param stamp  the turn the batch closed in, and the active player then; a batch still open is stamped with the
 *               turn it is read in
 */
public record RulesEventBatch(long id, List<RulesEvent> events, TurnStamp stamp) {

    public RulesEventBatch {
        events = List.copyOf(events);
        if (events.isEmpty()) {
            throw new IllegalArgumentException("A rules event batch holds at least one event");
        }
        Objects.requireNonNull(stamp, "stamp");
    }

    /** A batch stamped with no turn ({@link TurnStamp#NONE}). */
    public RulesEventBatch(long id, List<RulesEvent> events) {
        this(id, events, TurnStamp.NONE);
    }
}
