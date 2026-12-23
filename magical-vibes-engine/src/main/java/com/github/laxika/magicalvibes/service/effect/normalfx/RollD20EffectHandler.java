package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.ChoosesCoinFlipResultsFirst;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Rolls a d20 and resolves the branch for its result. The roll comes before anything else, so a roll Pokey, the
 * Scallywagg replaces with a coin flip is {@link ChoosesCoinFlipResultsFirst} for Krark's Thumb.
 */
@Component
@RequiredArgsConstructor
public class RollD20EffectHandler implements NormalEffectHandlerBean, ChoosesCoinFlipResultsFirst {

    private final GameLogService gameLogService;
    private final D20RollService d20RollService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RollD20Effect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        RollD20Effect rollEffect = (RollD20Effect) effect;
        D20RollService.D20RollResult rollResult = d20RollService.rollResult(
                gameData, entry.getControllerId(), rollEffect.diceCount());
        int rawResult = rollResult.result();
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(entry.getControllerId())
                + rollDescription(rollEffect.diceCount(), rollResult.wasD20Roll(), entry.getCard().getName())
                + ": " + rawResult + "."));
        entry.setEventValue(rawResult);
        if (rollResult.wasD20Roll()) {
            ActionEvents.diceRolled(
                    gameData, entry.getControllerId(), 1, rawResult);
            ActionEvents.dieResults(
                    gameData, entry.getControllerId(), 20, rawResult);
            if (rawResult == 20) {
                ActionEvents.natural20Rolled(gameData, entry.getControllerId());
            }
        } else if (rawResult == 20) {
            ActionEvents.coinFlipWon(gameData, entry.getControllerId());
        } else {
            ActionEvents.coinFlipLost(gameData, entry.getControllerId());
        }

        int result = rawResult;
        if (rollEffect.amountToSubtract() != null) {
            var source = entry.getSourcePermanentId() == null ? null
                    : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
            int amount = amountEvaluationService.evaluate(gameData, rollEffect.amountToSubtract(),
                    AmountContext.forStackEntry(entry, source));
            result -= amount;
        }
        if (rollEffect.amountToAdd() != null) {
            var source = entry.getSourcePermanentId() == null ? null
                    : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
            int amount = amountEvaluationService.evaluate(gameData, rollEffect.amountToAdd(),
                    AmountContext.forStackEntry(entry, source));
            result += amount;
        }

        boolean isTwenty = (rollEffect.twentyUsesRawResult() ? rawResult : result) == 20;
        CardEffect branch = result <= rollEffect.firstBranchMax()
                ? result <= 0 ? rollEffect.zeroOrLess() : rollEffect.oneToNine()
                : isTwenty && rollEffect.twenty() != null
                        ? rollEffect.twenty()
                        : rollEffect.tenToNineteen();
        if (branch == null) {
            return;
        }

        List<CardEffect> next = rollEffect.repeatOnHighBranch() && result > rollEffect.firstBranchMax()
                ? List.of(branch, new MayEffect(rollEffect.copyForRepeat(), "Roll again?"))
                : List.of(branch);
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, next);
    }

    private static String rollDescription(int diceCount, boolean rolled, String cardName) {
        if (diceCount == 1) {
            return (rolled ? " rolls a d20 for " : " flips a coin for ") + cardName;
        }
        return (rolled ? " rolls " + diceCount + " d20 for " : " flips " + diceCount + " coins for ") + cardName
                + " and keeps the highest result";
    }
}
