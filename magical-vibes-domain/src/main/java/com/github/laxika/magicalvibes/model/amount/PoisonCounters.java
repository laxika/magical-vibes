package com.github.laxika.magicalvibes.model.amount;

import java.util.Objects;

/**
 * The total number of poison counters the players in {@code scope} have: "for each poison counter your opponents have"
 * ({@link CountScope#OPPONENTS}), "the defending player has" ({@link CountScope#DEFENDING_PLAYER}), "target player has"
 * ({@link CountScope#TARGET_PLAYER}), "its controller has" read against each creature of a set
 * ({@link CountScope#SOURCE_CONTROLLER}).
 *
 * @param scope whose poison counters are counted
 */
public record PoisonCounters(CountScope scope) implements DynamicAmount {

    public PoisonCounters {
        Objects.requireNonNull(scope, "scope");
    }
}
