package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.condition.PlayerComparison;
import java.util.Objects;

/**
 * How many of the players a {@link PlayerComparison} is about it holds for: "the number of opponents who control more
 * lands than you" is {@code PlayersMeeting(Conditions.anOpponentHasMore(lands))}.
 */
public record PlayersMeeting(PlayerComparison comparison) implements DynamicAmount {

    public PlayersMeeting {
        Objects.requireNonNull(comparison, "comparison");
    }
}
