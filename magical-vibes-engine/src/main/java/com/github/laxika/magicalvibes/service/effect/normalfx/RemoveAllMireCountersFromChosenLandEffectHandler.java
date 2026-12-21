package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveAllMireCountersFromChosenLandEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Resolves Cyclopean Tomb's non-targeting choice of one tracked land. */
@Component
public class RemoveAllMireCountersFromChosenLandEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentCounterSupport permanentCounterSupport;
    private final PlayerInputService playerInputService;
    private final PredicateEvaluationService predicateEvaluationService;

    public RemoveAllMireCountersFromChosenLandEffectHandler(
            GameQueryService gameQueryService,
            GameLogService gameLogService,
            PermanentCounterSupport permanentCounterSupport,
            PlayerInputService playerInputService,
            PredicateEvaluationService predicateEvaluationService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.permanentCounterSupport = permanentCounterSupport;
        this.playerInputService = playerInputService;
        this.predicateEvaluationService = predicateEvaluationService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RemoveAllMireCountersFromChosenLandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var cleanup = (RemoveAllMireCountersFromChosenLandEffect) effect;
        if (cleanup.remainingLandIds().isEmpty()) {
            return;
        }
        List<UUID> eligibleIds = eligibleIds(gameData, cleanup.permanentFilter());
        if (eligibleIds.isEmpty()) {
            return;
        }

        PermanentChoiceContext.CyclopeanTombUpkeepLandChoice context =
                new PermanentChoiceContext.CyclopeanTombUpkeepLandChoice(
                        cleanup.delayedActionId(), cleanup.permanentFilter());
        if (eligibleIds.size() == 1) {
            completeChoice(gameData, entry, eligibleIds.getFirst(), context);
            return;
        }

        playerInputService.beginPermanentChoice(gameData, entry.getControllerId(), eligibleIds, context,
                entry.getCard().getName() + "'s delayed ability — Choose a land.");
    }

    /**
     * Removes every mire counter from the chosen tracked land for the parked resolution; nothing happens when no
     * resolution is parked or the land no longer qualifies. The caller ends the answer.
     */
    public void completeChoice(GameData gameData, UUID permanentId,
                               PermanentChoiceContext.CyclopeanTombUpkeepLandChoice context) {
        completeChoice(gameData, gameData.pendingEffectResolutionEntry, permanentId, context);
    }

    private void completeChoice(GameData gameData, StackEntry entry, UUID permanentId,
                                PermanentChoiceContext.CyclopeanTombUpkeepLandChoice context) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        if (entry == null || target == null
                || !gameQueryService.isLand(gameData, target)
                || !predicateEvaluationService.matchesPermanentPredicate(
                        gameData, target, context.permanentFilter())) {
            return;
        }

        int mireCounters = target.getCounterCount(CounterType.MIRE);
        if (mireCounters > 0) {
            permanentCounterSupport.removeCounterFromPermanent(
                    gameData, target, CounterType.MIRE, mireCounters);
            gameLogService.append(gameData, GameLog.builder().text("All mire counters are removed from ")
                    .ref(FaceDownVisibility.ref(gameData, target)).text(".").build());
            gameData.markCyclopeanTombLandRemoved(context.delayedActionId(), target.getId());
        }
    }

    private List<UUID> eligibleIds(GameData gameData,
                                   com.github.laxika.magicalvibes.model.filter.PermanentPredicate filter) {
        List<UUID> eligibleIds = new ArrayList<>();
        gameData.forEachPermanent((ignored, permanent) -> {
            if (gameQueryService.isLand(gameData, permanent)
                    && predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, filter)
                    && !gameQueryService.cantBeChosen(gameData, permanent)) {
                eligibleIds.add(permanent.getId());
            }
        });
        return eligibleIds;
    }
}
