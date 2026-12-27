package com.github.laxika.magicalvibes.model.condition;

/** The source permanent is prepared (it has a linked prepare-spell copy in exile). */
public record SourceIsPrepared() implements SourceCondition {

    @Override
    public String conditionName() {
        return "prepared";
    }

    @Override
    public String conditionNotMetReason() {
        return "source is not prepared";
    }
}
