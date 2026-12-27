package com.github.laxika.magicalvibes.model.condition;

/** Matches when an opponent of the source controller was dealt noncombat damage during the immediately preceding turn. */
public record OpponentDealtNoncombatDamageLastTurn() implements HistoryCondition {

    @Override
    public String conditionName() {
        return "an opponent was dealt noncombat damage last turn";
    }

    @Override
    public String conditionNotMetReason() {
        return "no opponent was dealt noncombat damage last turn";
    }
}
