package com.github.laxika.magicalvibes.model.rules;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.StackEntry;

import java.util.Objects;

/**
 * A spell or ability's targets were chosen as it was put on the stack (CR 601.2c, 602.2b, 603.3d): the event "whenever
 * [a permanent or player] becomes the target of a spell or ability" and "whenever a player chooses one or more targets"
 * abilities trigger on. The players and permanents it targets become its targets together (CR 603.2c).
 *
 * @param kind      what the event is
 * @param targeting the spell or ability on the stack whose targets were chosen
 * @param unchanged the targets it already had when an effect changed its targets or chose new ones: they are its
 *                  targets still, but don't become its targets again
 * @param targetIds the players and permanents that became its targets, each once, as the event happened; none
 *                  for {@link Kind#TARGETS_CHOSEN}
 */
public record TargetEvent(Kind kind, StackEntry targeting, Set<UUID> unchanged, List<UUID> targetIds)
        implements RulesEvent {

    /** What a target event is. */
    public enum Kind {
        /** Players and permanents became the targets of a spell. */
        BECAME_TARGET_OF_SPELL,
        /** Players and permanents became the targets of an activated or triggered ability. */
        BECAME_TARGET_OF_ABILITY,
        /** A player chose the spell or ability's targets: "whenever a player chooses one or more targets". */
        TARGETS_CHOSEN
    }

    public TargetEvent {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(targeting, "targeting");
        unchanged = Set.copyOf(unchanged);
        targetIds = List.copyOf(targetIds);
    }

    /** A player chose the targets of {@code targeting}. */
    public static TargetEvent targetsChosen(StackEntry targeting) {
        return new TargetEvent(Kind.TARGETS_CHOSEN, targeting, Set.of(), List.of());
    }
}
