package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChangeSpeedEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Resolves {@link ChangeSpeedEffect}: an increase gives a player with no speed that much speed (CR 702.179c); a
 * reduction leaves a player with no speed alone and stops at the effect's minimum.
 */
@Component
@RequiredArgsConstructor
public class ChangeSpeedEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChangeSpeedEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ChangeSpeedEffect change = (ChangeSpeedEffect) effect;
        for (UUID playerId : subjectResolutionService.players(gameData, entry, effect, change.players())) {
            Integer speed = gameData.playerSpeeds.get(playerId);
            int newSpeed;
            if (change.amount() > 0) {
                newSpeed = (speed == null ? 0 : speed) + change.amount();
            } else {
                if (speed == null) {
                    continue;
                }
                newSpeed = Math.max(Math.max(change.minimum(), 0), speed + change.amount());
                if (newSpeed >= speed) {
                    continue;
                }
            }
            gameData.playerSpeeds.put(playerId, newSpeed);
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId)
                    + (change.amount() > 0 ? "'s speed increases to " : "'s speed is reduced to ") + newSpeed + "."));
        }
    }
}
