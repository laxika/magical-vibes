package com.github.laxika.magicalvibes.model.condition;

/**
 * "If you cast this spell during your main phase": the spell was cast during its caster's precombat or postcombat main
 * phase, and that caster still controls it (a player who gained control of the spell didn't cast it).
 */
public record CastDuringMainPhase() implements CastCondition {

    @Override
    public String conditionName() {
        return "cast during the controller's main phase";
    }

    @Override
    public String conditionNotMetReason() {
        return "not cast during the controller's main phase";
    }
}
