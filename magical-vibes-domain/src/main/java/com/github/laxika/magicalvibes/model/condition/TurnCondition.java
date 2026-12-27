package com.github.laxika.magicalvibes.model.condition;

/**
 * A condition about the point the game is at: whose turn it is, which step or phase, day or night, an empty stack.
 */
public sealed interface TurnCondition extends Condition permits
        ControllerEndStep,
        ControllerMainPhase,
        ControllerTurn,
        DuringCombat,
        DuringDeclareAttackers,
        DuringYourDeclareBlockers,
        DuringYourDrawStep,
        DuringYourUntapStep,
        ExtraTurn,
        FirstCombatPhase,
        FirstUpkeepThisTurn,
        IsNight,
        NotControllerTurn,
        OpponentEndStep,
        StackIsEmpty {
}
