package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.amount.CountScope;

import java.util.Objects;

/**
 * "[A player / an opponent / each player / that player] ...": a condition about "you" judged for other players, each in
 * turn as its "you". "If an opponent has ten or less life" is {@code Conditions.anOpponent(Conditions.lifeAtMost(10))}.
 * It isn't met when there is no such player, whatever the inner condition says of nobody ("has at most two cards").
 *
 * @param players   the players it is about
 * @param each      whether every one of them has to meet the condition, instead of at least one
 * @param condition the condition, whose controller is the player it is judged for
 */
public record PlayerMeets(CountScope players, boolean each, Condition condition) implements CombinedCondition {

    public PlayerMeets {
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(condition, "condition");
    }

    @Override
    public String conditionName() {
        return who(players, each) + ": " + condition.conditionName();
    }

    @Override
    public String conditionNotMetReason() {
        return who(players, each) + ": " + condition.conditionNotMetReason();
    }

    /** The players in words, for the game log. */
    static String who(CountScope players, boolean each) {
        return switch (players) {
            case OPPONENTS -> each ? "each opponent" : "an opponent";
            case ANY_PLAYER -> each ? "each player" : "a player";
            default -> players.name().toLowerCase().replace('_', ' ');
        };
    }
}
