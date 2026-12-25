package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnRecords;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.UpcomingPhase;
import com.github.laxika.magicalvibes.model.effect.AdditionalUpkeepStepEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.UUID;

/**
 * Adds {@link AdditionalUpkeepStepEffect}'s upkeep steps to {@link TurnRecords#upcomingPhases}: directly after the
 * current step (CR 500.9), or after the current combat phase as beginning phases with only an upkeep step (CR 500.10).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdditionalUpkeepStepEffectHandler implements NormalEffectHandlerBean {

    private final AmountEvaluationService amountEvaluationService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AdditionalUpkeepStepEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        AdditionalUpkeepStepEffect additionalUpkeeps = (AdditionalUpkeepStepEffect) effect;
        // Paradox Haze gives the step to the enchanted player, the entry's target.
        UUID playerId = additionalUpkeeps.placement() == AdditionalUpkeepStepEffect.Placement.AFTER_THIS_STEP
                && entry.getTargetId() != null ? entry.getTargetId() : entry.getControllerId();
        if (!playerId.equals(gameData.activePlayerId)) {
            // "You get" steps only in your own turn (CR 500.10a).
            return;
        }
        int count = amountEvaluationService.evaluate(gameData, additionalUpkeeps.count(),
                AmountContext.forStackEntry(entry, null));
        if (count <= 0) {
            return;
        }

        switch (additionalUpkeeps.placement()) {
            case AFTER_THIS_STEP -> {
                Collections.nCopies(count, TurnStep.UPKEEP).forEach(gameData.turnRecords.upcomingPhases::addAfterThisStep);
                String playerName = gameData.playerIdToName.get(playerId);
                String logEntry = count == 1
                        ? playerName + " gets an additional upkeep step."
                        : playerName + " gets " + count + " additional upkeep steps.";
                gameLogService.append(gameData, GameLog.text(logEntry));
                log.info("Game {} - {} gets {} additional upkeep step(s)", gameData.id, playerName, count);
            }
            case AFTER_THIS_COMBAT_PHASE -> {
                gameData.addPhasesAfterThisPhase(Collections.nCopies(count, UpcomingPhase.additionalUpkeep()));
                String logEntry = count == 1
                        ? "After this combat phase, there is an additional upkeep step."
                        : "After this combat phase, there are " + count + " additional upkeep steps.";
                gameLogService.append(gameData, GameLog.text(logEntry));
                log.info("Game {} - {} queued {} additional upkeep step(s)",
                        gameData.id, entry.getCard().getName(), count);
            }
        }
    }
}
