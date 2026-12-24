package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetPlayerCommandersToCommandZoneEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Returns every commander the target player controls, or the permanents the effect's subject names, to their owners'
 * command zone as one event (CR 603.2c, 603.10a).
 */
@Component
@RequiredArgsConstructor
public class ReturnTargetPlayerCommandersToCommandZoneEffectHandler implements NormalEffectHandlerBean {

    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnTargetPlayerCommandersToCommandZoneEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var returning = (ReturnTargetPlayerCommandersToCommandZoneEffect) effect;
        List<Permanent> commanders;
        if (returning.subject() != null) {
            commanders = subjectResolutionService.permanents(gameData, entry, effect, returning.subject());
        } else {
            UUID targetPlayerId = entry.getTargetId();
            if (targetPlayerId == null) {
                return;
            }
            commanders = gameData.playerBattlefields
                    .getOrDefault(targetPlayerId, List.of())
                    .stream()
                    .filter(gameData::isCommander)
                    .toList();
        }

        // One instruction, one event (CR 603.2c, 603.10a).
        departureService.departNow(gameData, DepartureBatch.moving(commanders, Destination.commandZone()),
                DepartureService.Hooks.afterEach((intent, commander, snapshot, leftFor) -> {
                    if (leftFor == Zone.COMMAND) {
                        gameLogService.append(gameData, GameLog.cardThen(
                                commander.getCard(), " is returned to its owner's command zone."));
                    }
                }));
        permanentRemovalService.removeOrphanedAuras(gameData);
    }
}
