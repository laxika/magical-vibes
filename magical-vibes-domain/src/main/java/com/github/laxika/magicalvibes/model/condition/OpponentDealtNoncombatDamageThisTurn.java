package com.github.laxika.magicalvibes.model.condition;

/**
 * An opponent of the source controller has been dealt noncombat damage this turn, read from
 * {@code GameData.noncombatDamageDealtToPlayersThisTurn} (Grim Repriser's activation restriction).
 */
public record OpponentDealtNoncombatDamageThisTurn() implements Condition {

    @Override
    public String conditionName() {
        return "an opponent has been dealt noncombat damage this turn";
    }

    @Override
    public String conditionNotMetReason() {
        return "no opponent has been dealt noncombat damage this turn";
    }
}
