package com.github.laxika.magicalvibes.model.condition;

/** The controller has scried at least once this turn. */
public record ControllerScriedThisTurn() implements Condition {

    @Override
    public String conditionName() {
        return "scried this turn";
    }

    @Override
    public String conditionNotMetReason() {
        return "you haven't scried this turn";
    }
}
