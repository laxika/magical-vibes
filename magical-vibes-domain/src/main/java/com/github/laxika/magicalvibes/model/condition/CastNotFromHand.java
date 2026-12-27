package com.github.laxika.magicalvibes.model.condition;

/** The spell was cast from anywhere other than its caster's hand (e.g. flashback, or another player's hand under Sen Triplets). */
public record CastNotFromHand() implements CastCondition {

    @Override
    public String conditionName() {
        return "cast from anywhere other than your hand";
    }

    @Override
    public String conditionNotMetReason() {
        return "spell was cast from hand";
    }
}
