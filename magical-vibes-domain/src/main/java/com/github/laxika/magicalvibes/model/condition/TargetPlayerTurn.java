package com.github.laxika.magicalvibes.model.condition;

/**
 * "That player's turn": the player the condition is judged for is the active player. It is the target player, for a
 * triggered ability the player its event is about ("if it isn't that player's turn", "during their turn"), and the player
 * a static cast lock is judged for ("players can cast spells only during their own turns" restricts while it isn't met).
 */
public record TargetPlayerTurn() implements TargetCondition {

    @Override
    public String conditionName() {
        return "that player's turn";
    }

    @Override
    public String conditionNotMetReason() {
        return "it is not that player's turn";
    }
}
