package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.RollDiceEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Rolls the dice of a {@link RollDiceEffect} and puts the branches of their results next. */
@Component
@RequiredArgsConstructor
public class RollDiceEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final DiceRollService diceRollService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RollDiceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        RollDiceEffect rollEffect = (RollDiceEffect) effect;
        Permanent source = entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        int diceCount = amountEvaluationService.evaluate(gameData, rollEffect.diceCount(),
                AmountContext.forStackEntry(entry, source));
        if (diceCount <= 0) {
            return;
        }

        List<Integer> results = diceRollService.rollDice(
                gameData, entry.getControllerId(), rollEffect.sides(), diceCount);
        String dice = diceCount == 1 ? "a d" + rollEffect.sides() + " for " : diceCount + " d" + rollEffect.sides() + " for ";
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(entry.getControllerId())
                + " rolls " + dice + entry.getCard().getName() + ": "
                + (diceCount == 1 ? results.getFirst() : results) + "."));
        if (rollEffect.rollsOneDie()) {
            entry.setXValue(results.getFirst());
        }
        if (rollEffect.trackedResult() != null) {
            entry.setEventValue(Collections.frequency(results, rollEffect.trackedResult()));
        }
        ActionEvents.diceRolled(gameData, entry.getControllerId(), diceCount, results.getLast());
        ActionEvents.dieResults(gameData, entry.getControllerId(), rollEffect.sides(),
                results.stream().mapToInt(Integer::intValue).toArray());

        if (rollEffect.branches().isEmpty()) {
            return;
        }
        List<CardEffect> branchEffects = results.stream()
                .map(result -> rollEffect.branches().get(result - 1))
                .filter(Objects::nonNull)
                .toList();
        if (!branchEffects.isEmpty()) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, combineTokenBranches(branchEffects));
        }
    }

    /**
     * Tokens created for several dice results by one roll instruction are created simultaneously, so
     * the per-result token branches are folded into a single creation event.
     */
    private static List<CardEffect> combineTokenBranches(List<CardEffect> branchEffects) {
        List<CreateTokenEffect> tokenBranches = branchEffects.stream()
                .filter(RollDiceEffectHandler::isCombinableTokenBranch)
                .map(CreateTokenEffect.class::cast)
                .toList();
        if (tokenBranches.size() < 2) {
            return branchEffects;
        }
        List<CardEffect> combined = new ArrayList<>();
        boolean tokensAdded = false;
        for (CardEffect branch : branchEffects) {
            if (!isCombinableTokenBranch(branch)) {
                combined.add(branch);
            } else if (!tokensAdded) {
                combined.add(tokenBranches.getFirst()
                        .withSimultaneousTokens(tokenBranches.subList(1, tokenBranches.size())));
                tokensAdded = true;
            }
        }
        return combined;
    }

    private static boolean isCombinableTokenBranch(CardEffect branch) {
        return branch instanceof CreateTokenEffect token
                && token.amount() instanceof Fixed && token.simultaneousTokens().isEmpty();
    }
}
