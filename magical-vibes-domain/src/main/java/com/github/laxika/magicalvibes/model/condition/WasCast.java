package com.github.laxika.magicalvibes.model.condition;

/**
 * The permanent entered the battlefield by resolving as a spell that was cast, or the resolving spell was cast.
 *
 * @param byController "if you cast it": the spell must have been cast by the controller of the ability being checked,
 *                     compared with the caster the permanent (or the resolving spell) recorded; false is "if it was
 *                     cast", which accepts a spell cast by any player
 */
public record WasCast(boolean byController) implements CastCondition, EntryFactCondition {

    public WasCast() {
        this(false);
    }

    @Override
    public String conditionName() {
        return "was cast";
    }

    @Override
    public String conditionNotMetReason() {
        return "it was not cast";
    }
}
