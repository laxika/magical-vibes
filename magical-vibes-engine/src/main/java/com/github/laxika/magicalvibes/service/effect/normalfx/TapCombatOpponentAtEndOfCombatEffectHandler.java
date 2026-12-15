package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.TapCombatOpponentAtEndOfCombatEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.Set;

/**
 * Resolves the "At end of combat" trigger carrying {@link TapCombatOpponentAtEndOfCombatEffect}:
 * taps each creature that blocked the source this turn and keeps it from untapping during its
 * controller's next untap step. See Joven's Ferrets.
 */
@Component
@RequiredArgsConstructor
public class TapCombatOpponentAtEndOfCombatEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final TapUntapSupport tapUntapSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TapCombatOpponentAtEndOfCombatEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        Set<UUID> blockerIds = BlockHistory.combatOpponents(gameData.turnHistory(), entry.getSourcePermanentId());
        for (UUID blockerId : blockerIds) {
            tapAndLock(gameData, entry, blockerId);
        }
    }

    private void tapAndLock(GameData gameData, StackEntry entry, UUID permanentId) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        if (target == null || !gameQueryService.isCreature(gameData, target)) {
            return;
        }
        tapUntapSupport.tapPermanent(gameData, target);
        gameData.skipNextUntapSteps(entry, target.getId(), 1, null);
        gameLogService.append(gameData, GameLog.cardThen(target.getCard(),
                " is tapped and doesn't untap during its controller's next untap step."));
    }
}
