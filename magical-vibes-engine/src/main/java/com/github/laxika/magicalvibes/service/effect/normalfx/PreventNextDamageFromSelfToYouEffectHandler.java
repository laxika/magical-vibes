package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PlayerSourceNextDamageShield;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PreventNextDamageFromSelfToYouEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link PreventNextDamageFromSelfToYouEffect}: installs a one-shot CoP-style shield
 * protecting the activating player from the next damage event dealt by the ability's source.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PreventNextDamageFromSelfToYouEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PreventNextDamageFromSelfToYouEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourceId = entry.getSourcePermanentId();
        UUID playerId = entry.getControllerId();
        if (sourceId == null || playerId == null) {
            return;
        }

        gameData.addShield(new PlayerSourceNextDamageShield(playerId, sourceId));

        String playerName = gameData.playerIdToName.get(playerId);
        GameText sourceName = GameText.of(FaceDownVisibility.ref(gameData, entry));
        gameLogService.append(gameData, GameLog.builder().text("The next time ").text(sourceName)
                .text(" would deal damage to " + playerName + " this turn, it is prevented.").build());
        log.info("Game {} - {} shielded from next damage by {}", gameData.id, playerName, sourceName);
    }
}
