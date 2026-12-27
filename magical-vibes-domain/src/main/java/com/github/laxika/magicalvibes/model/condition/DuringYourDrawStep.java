package com.github.laxika.magicalvibes.model.condition;

/** Met during the draw step when the controller is the active player ("during your draw step"). */
public record DuringYourDrawStep() implements TurnCondition {

    @Override
    public String conditionName() {
        return "during your draw step";
    }

    @Override
    public String conditionNotMetReason() {
        return "not during your draw step";
    }
}
