package com.github.laxika.magicalvibes.model.condition;

/**
 * A creature dealt damage by the source permanent this turn died (Krovikan Vampire intervening-if).
 * Read from the turn's damage history ({@code DamageHistory.damagedCreatureDeaths}): such a death counts for the
 * rest of the turn even if the card later leaves the graveyard.
 */
public record SourceDamagedCreatureDiedThisTurn() implements SourceCondition {

    @Override
    public String conditionName() {
        return "a creature dealt damage by this creature this turn died";
    }

    @Override
    public String conditionNotMetReason() {
        return "no creature dealt damage by this creature this turn died";
    }
}
