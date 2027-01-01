package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RollTwoDiceChooseOneEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Rolls two dice once and asks the controller which result to use: the chosen result becomes the entry's X and the other
 * its event value, for the steps after it. Two equal results leave nothing to choose.
 */
@Component
@RequiredArgsConstructor
public class RollTwoDiceChooseOneEffectHandler implements NormalEffectHandlerBean {

    private final DiceRollService diceRollService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RollTwoDiceChooseOneEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        int sides = ((RollTwoDiceChooseOneEffect) effect).sides();
        List<Integer> rolls = diceRollService.rollDice(gameData, entry.getControllerId(), sides, 2);
        int firstRoll = rolls.get(0);
        int secondRoll = rolls.get(1);
        entry.setXValue(firstRoll);
        entry.setEventValue(secondRoll);

        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(entry.getControllerId())
                + " rolls two d" + sides + " for " + entry.getCard().getName() + ": "
                + firstRoll + " and " + secondRoll + "."));
        ActionEvents.diceRolled(
                gameData, entry.getControllerId(), 2, Math.max(firstRoll, secondRoll));
        ActionEvents.dieResults(
                gameData, entry.getControllerId(), sides, firstRoll, secondRoll);
        if (firstRoll != secondRoll) {
            playerInputService.beginDieResultChoice(gameData, entry.getControllerId(), firstRoll, secondRoll);
        }
    }
}
