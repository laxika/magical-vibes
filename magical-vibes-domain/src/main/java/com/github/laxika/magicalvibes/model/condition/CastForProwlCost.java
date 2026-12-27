package com.github.laxika.magicalvibes.model.condition;

/** The spell was cast for its prowl cost (CR 702.76a), e.g. Latchkey Faerie's "if its prowl cost was paid". */
public record CastForProwlCost() implements CastCondition, EntryFactCondition {

    @Override
    public String conditionName() {
        return "prowl cost paid";
    }

    @Override
    public String conditionNotMetReason() {
        return "prowl cost was not paid";
    }
}
