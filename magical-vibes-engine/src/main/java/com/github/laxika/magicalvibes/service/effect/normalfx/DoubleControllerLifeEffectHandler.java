package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleControllerLifeEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.MaroGoneNutsSupport;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Doubles a player's life total.
 *
 * <p>Marked {@link AsksDeathReplacementsFirst}: the new life total is its first change, so a Lich's Duel Mastery
 * the life loss of a doubled negative total would sacrifice instead (CR 701.10d) is asked about (CR 616.1) before
 * the life total changes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DoubleControllerLifeEffectHandler implements NormalEffectHandlerBean, AsksDeathReplacementsFirst {

    private final LifeSupport lifeSupport;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DoubleControllerLifeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID playerId = subjectResolutionService.player(gameData, entry, effect,
                ((DoubleControllerLifeEffect) effect).player());
        if (playerId == null) return;

        int currentLife = gameData.getLife(playerId);
        lifeSupport.applySetLifeTotal(gameData, playerId,
                currentLife * MaroGoneNutsSupport.apply(gameQueryService, gameData, effect, 2));
        // A replacement effect may have changed the gain or loss, or its order may still be asked (CR 616.1).
        int newLife = gameData.getLife(playerId);
        if (newLife != currentLife) {
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(gameData,
                    GameLog.text(playerName + "'s life total is doubled from " + currentLife + " to " + newLife + "."));
            log.info("Game {} - {}'s life doubled from {} to {}", gameData.id, playerName, currentLife, newLife);
        }
    }
}
