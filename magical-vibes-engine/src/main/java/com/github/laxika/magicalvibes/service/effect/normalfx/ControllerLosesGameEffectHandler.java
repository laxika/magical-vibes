package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.outcome.LossOutcome;
import com.github.laxika.magicalvibes.service.outcome.LossReason;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ControllerLosesGameEffectHandler implements NormalEffectHandlerBean, AsksDeathReplacementsFirst {

    private final GameOutcomeService gameOutcomeService;
    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ControllerLosesGameEffect.class;
    }

    /** Each player the subject names loses the game at once ({@link #playersLose}). */
    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        playersLose(gameData, entry, subjectResolutionService.players(gameData, entry, effect,
                ((ControllerLosesGameEffect) effect).player()));
    }

    /**
     * Each of {@code players} still in the game loses it at once, from {@code entry}'s source (CR 104.4a: if every
     * remaining player loses, the game is a draw). A player who can't lose, or whose loss a replacement changed, is
     * not among them. Also the loss an engine-built step names a player for directly (Etrata's third hit counter).
     */
    public void playersLose(GameData gameData, StackEntry entry, List<UUID> players) {
        List<UUID> losers = new ArrayList<>();
        for (UUID losingPlayerId : players) {
            if (gameData.playerIds.contains(losingPlayerId) && loses(gameData, entry, losingPlayerId)) {
                losers.add(losingPlayerId);
            }
        }
        if (losers.isEmpty()) {
            return;
        }
        if (losers.size() >= gameData.playerIds.size()) {
            gameOutcomeService.declareDraw(gameData);
            return;
        }
        gameOutcomeService.declareWinner(gameData, gameQueryService.getOpponentId(gameData, losers.getFirst()));
    }

    /** Whether {@code losingPlayerId} loses: neither prevented nor replaced. */
    private boolean loses(GameData gameData, StackEntry entry, UUID losingPlayerId) {
        LossOutcome outcome = gameOutcomeService.resolveLoss(gameData, losingPlayerId, LossReason.EFFECT);
        if (outcome == LossOutcome.PREVENTED) {
            String logEntry = gameData.playerIdToName.get(losingPlayerId) + " can't lose the game.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} can't lose the game (protected)", gameData.id,
                    gameData.playerIdToName.get(losingPlayerId));
            return false;
        }
        if (outcome == LossOutcome.REPLACED) {
            // A replacer (Lich's Mirror) already logged and reset the game — nobody wins.
            return false;
        }

        String loserName = gameData.playerIdToName.get(losingPlayerId);
        gameLogService.append(gameData, GameLog.textCardText(loserName + " loses the game from ", entry.getCard(), "."));
        log.info("Game {} - {} loses the game from {}", gameData.id, loserName, entry.getCard().getName());
        return true;
    }
}
