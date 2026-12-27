package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.condition.ControllerEndStep;
import com.github.laxika.magicalvibes.model.condition.ControllerMainPhase;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.condition.DuringCombat;
import com.github.laxika.magicalvibes.model.condition.DuringDeclareAttackers;
import com.github.laxika.magicalvibes.model.condition.DuringYourDeclareBlockers;
import com.github.laxika.magicalvibes.model.condition.DuringYourDrawStep;
import com.github.laxika.magicalvibes.model.condition.DuringYourUntapStep;
import com.github.laxika.magicalvibes.model.condition.ExtraTurn;
import com.github.laxika.magicalvibes.model.condition.FirstCombatPhase;
import com.github.laxika.magicalvibes.model.condition.FirstUpkeepThisTurn;
import com.github.laxika.magicalvibes.model.condition.IsNight;
import com.github.laxika.magicalvibes.model.condition.NotControllerTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentEndStep;
import com.github.laxika.magicalvibes.model.condition.StackIsEmpty;
import com.github.laxika.magicalvibes.model.condition.TurnCondition;
import com.github.laxika.magicalvibes.model.rules.StepHistory;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;

/** Judges each {@link TurnCondition}, a condition about the point the game is at. */
final class TurnConditionEvaluator {

    boolean isMet(GameData gameData, TurnCondition condition, ConditionContext ctx) {
        return switch (condition) {
            case ExtraTurn ignored -> gameData.isExtraTurn();
            case StackIsEmpty ignored -> gameData.stack.isEmpty();
            case DuringCombat ignored ->
                    gameData.currentStep != null && gameData.currentStep.isCombatPhase();
            case DuringDeclareAttackers ignored ->
                    gameData.currentStep == TurnStep.DECLARE_ATTACKERS;
            case DuringYourUntapStep ignored ->
                    gameData.currentStep == TurnStep.UNTAP
                            && ctx.controllerId() != null
                            && ctx.controllerId().equals(gameData.activePlayerId);
            case DuringYourDrawStep ignored ->
                    gameData.currentStep == TurnStep.DRAW
                            && ctx.controllerId() != null
                            && ctx.controllerId().equals(gameData.activePlayerId);
            case DuringYourDeclareBlockers ignored ->
                    gameData.currentStep == TurnStep.DECLARE_BLOCKERS
                            && ctx.controllerId() != null
                            && ctx.controllerId().equals(gameData.activePlayerId);
            case FirstCombatPhase ignored ->
                    gameData.isFirstCombatPhase();
            case IsNight ignored ->
                    gameData.dayNight == DayNight.NIGHT;
            case ControllerTurn ignored ->
                    ctx.controllerId() != null && ctx.controllerId().equals(gameData.activePlayerId);
            case ControllerMainPhase ignored ->
                    ctx.controllerId() != null
                            && ctx.controllerId().equals(gameData.activePlayerId)
                            && (gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                            || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN);
            case OpponentEndStep ignored ->
                    ctx.controllerId() != null
                            && !ctx.controllerId().equals(gameData.activePlayerId)
                            && gameData.currentStep == TurnStep.END_STEP;
            case ControllerEndStep ignored ->
                    ctx.controllerId() != null
                            && ctx.controllerId().equals(gameData.activePlayerId)
                            && gameData.currentStep == TurnStep.END_STEP;
            case NotControllerTurn ignored ->
                    ctx.controllerId() != null && !ctx.controllerId().equals(gameData.activePlayerId);
            case FirstUpkeepThisTurn ignored -> StepHistory.count(
                    gameData.turnHistory(), StepTrigger.Moment.UPKEEP, gameData.activePlayerId) == 1;
        };
    }
}
