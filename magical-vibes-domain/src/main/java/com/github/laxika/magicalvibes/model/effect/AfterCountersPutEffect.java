package com.github.laxika.magicalvibes.model.effect;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * The rest of {@code effect}, which reads the counters it put: an instruction the engine inserts into the resolving
 * entry once they are on, which may be after their replacements were ordered (CR 616.1). {@code counters} is how many
 * each permanent or player got as the replacements left them; one that got none isn't in it. No card has it itself.
 */
public record AfterCountersPutEffect(CardEffect effect, Map<UUID, Integer> counters) implements CardEffect {

    public AfterCountersPutEffect {
        Objects.requireNonNull(effect, "effect");
        counters = Map.copyOf(counters);
    }

    /** How many counters were put in all. */
    public int total() {
        return counters.values().stream().mapToInt(Integer::intValue).sum();
    }
}
