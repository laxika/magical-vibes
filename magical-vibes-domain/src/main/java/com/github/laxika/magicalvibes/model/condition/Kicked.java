package com.github.laxika.magicalvibes.model.condition;

/** The spell or permanent was kicked (CR 702.33d). */
public record Kicked() implements CastCondition, EntryFactCondition {

    @Override
    public String conditionName() {
        return "kicked";
    }

    @Override
    public String conditionNotMetReason() {
        return "spell was not kicked";
    }
}
