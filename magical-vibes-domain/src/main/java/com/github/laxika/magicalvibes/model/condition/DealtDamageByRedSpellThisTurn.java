package com.github.laxika.magicalvibes.model.condition;

/**
 * The controller was dealt damage this turn by a red instant or sorcery spell (Suffocation's
 * "Cast this spell only if you were dealt damage this turn by a red instant or sorcery spell").
 * Reads the turn's damage history ({@code DamageHistory.lastRedSpellControllerThatDealtDamageTo}).
 */
public record DealtDamageByRedSpellThisTurn() implements HistoryCondition {

    @Override
    public String conditionName() {
        return "you were dealt damage this turn by a red instant or sorcery spell";
    }

    @Override
    public String conditionNotMetReason() {
        return "you were not dealt damage this turn by a red instant or sorcery spell";
    }
}
