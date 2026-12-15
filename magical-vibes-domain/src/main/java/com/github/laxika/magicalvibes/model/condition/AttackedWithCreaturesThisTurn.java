package com.github.laxika.magicalvibes.model.condition;

/**
 * The controller attacked with at least {@code minimum} different creatures this turn, across every
 * combat phase of the turn; a creature declared as an attacker in two combats counts once (read from
 * {@code AttackHistory.creaturesAttackedWith}). Used by Windbrisk Heights.
 */
public record AttackedWithCreaturesThisTurn(int minimum) implements Condition {

    @Override
    public String conditionName() {
        return "attacked with " + minimum + " or more creatures this turn";
    }

    @Override
    public String conditionNotMetReason() {
        return "you didn't attack with " + minimum + " or more creatures this turn";
    }
}
