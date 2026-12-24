package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.FlipUntilLoseEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ChoosesCoinFlipResultsAtCheckpoints;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.EffectHandler;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link FlipUntilLoseEffect}. Flips that stop at a loss are made one at a time; each won flip ends on a
 * coin-flip checkpoint whose resume point is the number of flips won so far, so a Krark's Thumb choice on a later flip
 * resumes with the next coin. A counted set that doesn't stop is flipped at once by its first coin-flip call, before
 * anything else. A won flip fires the won event and a lost one the lost event (CR 705.2); a heads-or-tails coin fires
 * neither, unless Edgar, King of Figaro made it a won flip. Records {@link StepKind#FLIP} (the flips won, or the heads)
 * after the last flip, before the all-wins effect. A flip for each object or player flips every coin before anything
 * else too (the controller's coins as one event, or each player's own coin in APNAP order) and records each flip with
 * what it was for.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FlipUntilLoseEffectHandler implements NormalEffectHandlerBean, ChoosesCoinFlipResultsAtCheckpoints {

    private final EffectHandlerRegistry effectHandlerRegistry;
    private final GameLogService gameLogService;
    private final CoinFlipService coinFlipService;
    private final AmountEvaluationService amountEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return FlipUntilLoseEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var flipEffect = (FlipUntilLoseEffect) effect;
        if (flipEffect.flipsFor() != null) {
            flipForEach(gameData, entry, flipEffect);
            return;
        }
        UUID controllerId = entry.getControllerId();
        int coins = flipEffect.coins() == null ? Integer.MAX_VALUE
                : Math.max(0, amountEvaluationService.evaluate(gameData, flipEffect.coins(),
                        AmountContext.forStackEntry(entry, null)));

        int wins;
        boolean lostAny;
        if (flipEffect.stopAtLoss()) {
            wins = coinFlipService.resumePoint(gameData, effect);
            lostAny = false;
            while (wins < coins) {
                CoinFlipService.CoinFlipResult result = coinFlipService.flip(gameData, controllerId);
                logContestedFlip(gameData, entry, result);
                fireFlipEvent(gameData, controllerId, flipEffect, result);
                if (!result.heads()) {
                    lostAny = true;
                    break;
                }
                wins++;
                dispatch(gameData, entry, flipEffect.perWin());
                coinFlipService.checkpoint(gameData, effect, wins);
            }
        } else {
            List<CoinFlipService.CoinFlipResult> results = coinFlipService.flipCoins(gameData, controllerId, coins);
            wins = (int) results.stream().filter(CoinFlipService.CoinFlipResult::heads).count();
            lostAny = wins < results.size();
            String playerName = gameData.playerIdToName.get(controllerId);
            gameLogService.append(gameData, GameLog.text(playerName + " flips " + coins + " coins for "
                    + entry.getCard().getName() + ": " + wins + " heads"
                    + coinFlipService.replacementDetailsForCoins(results) + "."));
            for (CoinFlipService.CoinFlipResult result : results) {
                if (flipEffect.contested()) {
                    logContestedFlip(gameData, entry, result);
                }
                fireFlipEvent(gameData, controllerId, flipEffect, result);
            }
            for (CoinFlipService.CoinFlipResult result : results) {
                if (result.heads()) {
                    dispatch(gameData, entry, flipEffect.perWin());
                }
            }
        }

        entry.recordStep(StepKind.FLIP, StepOutcome.ofAmount(wins, List.of(controllerId)));
        if (!lostAny) {
            dispatch(gameData, entry, flipEffect.allWins());
        }
    }

    /**
     * One coin for each object or player of {@link FlipUntilLoseEffect#flipsFor()}, all flipped before anything else
     * (the controller's as one event; each player's own as one event each), then each logged with what it was for, the
     * won and lost events fired, and every flip recorded with what it was for.
     */
    private void flipForEach(GameData gameData, StackEntry entry, FlipUntilLoseEffect flipEffect) {
        FlipUntilLoseEffect.FlipsFor flipsFor = flipEffect.flipsFor();
        UUID controllerId = entry.getControllerId();
        List<UUID> forIds = flipsFor.permanents() != null
                ? subjectResolutionService.permanentIds(gameData, entry, flipEffect, flipsFor.permanents())
                : subjectResolutionService.players(gameData, entry, flipEffect, flipsFor.players());
        List<UUID> flipperIds = flipsFor.eachFlips() ? forIds : Collections.nCopies(forIds.size(),
                controllerId);
        List<CoinFlipService.CoinFlipResult> results = flipsFor.eachFlips()
                ? coinFlipService.flipEach(gameData, forIds)
                : coinFlipService.flipCoins(gameData, controllerId, forIds.size());

        String sourceName = entry.getCard().getName();
        List<StepOutcome.Flip> flips = new ArrayList<>(forIds.size());
        int heads = 0;
        for (int index = 0; index < forIds.size(); index++) {
            UUID flipperId = flipperIds.get(index);
            UUID forId = forIds.get(index);
            CoinFlipService.CoinFlipResult result = results.get(index);
            String flipperName = gameData.playerIdToName.get(flipperId);
            GameText forWhat = flipsFor.eachFlips() ? GameText.empty()
                    : GameText.builder().text(" for ").append(forName(gameData, flipsFor, forId)).build();
            gameLogService.append(gameData, (flipEffect.contested()
                    ? GameLog.builder().text(flipperName + (result.heads() ? " wins" : " loses")
                            + " the coin flip for " + sourceName).text(forWhat)
                    : GameLog.builder().text(flipperName + "'s coin flip for " + sourceName + " comes up "
                            + (result.heads() ? "heads" : "tails")).text(forWhat))
                    .text(coinFlipService.replacementDetails(result) + ".").build());
            fireFlipEvent(gameData, flipperId, flipEffect, result);
            flips.add(new StepOutcome.Flip(flipperId, forId, result.heads()));
            if (result.heads()) {
                heads++;
            }
        }
        entry.recordStep(StepKind.FLIP, StepOutcome.ofFlips(heads, flipperIds, flips));
    }

    private GameText forName(GameData gameData, FlipUntilLoseEffect.FlipsFor flipsFor, UUID forId) {
        if (flipsFor.players() != null) {
            return GameText.plain(gameData.playerIdToName.get(forId));
        }
        Permanent permanent = gameQueryService.findPermanentById(gameData, forId);
        return permanent == null ? GameText.plain("a permanent")
                : GameText.of(FaceDownVisibility.ref(gameData, permanent));
    }

    private void logContestedFlip(GameData gameData, StackEntry entry, CoinFlipService.CoinFlipResult result) {
        String playerName = gameData.playerIdToName.get(entry.getControllerId());
        gameLogService.append(gameData, GameLog.text(playerName
                + (result.heads() ? " wins" : " loses") + " the coin flip for " + entry.getCard().getName()
                + coinFlipService.replacementDetails(result) + "."));
    }

    /**
     * A won flip fires the won event and a lost one the lost event (CR 705.2); a heads-or-tails coin is neither, unless
     * Edgar, King of Figaro made it a won flip (its ruling). A Pokey d20 roll is no coin flip.
     */
    private static void fireFlipEvent(GameData gameData, UUID controllerId, FlipUntilLoseEffect flipEffect,
                                      CoinFlipService.CoinFlipResult result) {
        if (!result.isActualCoinFlip()) {
            return;
        }
        if (result.heads() && (flipEffect.contested() || result.edgarApplied())) {
            ActionEvents.coinFlipWon(gameData, controllerId);
        } else if (!result.heads() && flipEffect.contested()) {
            ActionEvents.coinFlipLost(gameData, controllerId);
        }
    }

    private void dispatch(GameData gameData, StackEntry entry, CardEffect effect) {
        if (effect == null) {
            return;
        }
        if (effect instanceof SequenceEffect sequence) {
            for (CardEffect step : sequence.steps()) {
                dispatch(gameData, entry, step);
            }
            return;
        }
        if (effect instanceof ConditionalEffect conditional) {
            if (conditionEvaluationService.isMet(gameData, conditional.condition(),
                    ConditionContext.forStackEntry(entry))) {
                dispatch(gameData, entry, conditional.wrapped());
            }
            return;
        }
        EffectHandler handler = effectHandlerRegistry.getHandler(effect);
        if (handler != null) {
            handler.resolve(gameData, entry, effect);
        } else {
            log.warn("No handler for coin-flip branch effect: {}", effect.getClass().getSimpleName());
        }
    }
}
