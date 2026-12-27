package com.github.laxika.magicalvibes.model.condition;

/**
 * The permanent was cast using web-slinging (CR 702.188a): its own, or the web-slinging a permanent gave the spell
 * (Amazing Spider-Man), e.g. Scarlet Spider's "If Scarlet Spider was cast using web-slinging". Another alternative cost
 * isn't web-slinging, and a copy that wasn't cast wasn't cast using it.
 */
public record CastUsingWebSlinging() implements CastCondition, EntryFactCondition {

    @Override
    public String conditionName() {
        return "cast using web-slinging";
    }

    @Override
    public String conditionNotMetReason() {
        return "not cast using web-slinging";
    }
}
