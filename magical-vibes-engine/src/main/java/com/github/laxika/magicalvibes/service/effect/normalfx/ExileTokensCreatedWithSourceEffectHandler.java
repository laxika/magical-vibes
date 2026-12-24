package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTokensCreatedWithSourceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.UUID;

/**
 * Resolves the source's cleanup trigger for a Stangg-style token relationship.
 */
@Component
@RequiredArgsConstructor
public class ExileTokensCreatedWithSourceEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTokensCreatedWithSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var exile = (ExileTokensCreatedWithSourceEffect) effect;
        UUID sourceId = exile.sourcePermanentId() != null
                ? exile.sourcePermanentId() : entry.getSourcePermanentId();
        if (sourceId == null) {
            return;
        }

        if (exile.atNextEndStep()) {
            gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(Triggers.endStep(
                    ActivePlayer.ANY), entry.getControllerId(), entry.getCard(), sourceId, null,
                    new ExileTokensCreatedWithSourceEffect(sourceId)));
            return;
        }

        Set<UUID> tracked = gameData.sourceCreatedTokens.remove(sourceId);
        if (tracked == null || tracked.isEmpty()) {
            return;
        }
        Set<UUID> kept = ConcurrentHashMap.newKeySet();
        if (exile.others()) {
            // "All other tokens": the ones this resolution created stay, still created with the source.
            tracked.stream().filter(entry.getCreatedPermanentIds()::contains).forEach(kept::add);
            if (!kept.isEmpty()) {
                gameData.sourceCreatedTokens.put(sourceId, kept);
            }
        }
        Set<UUID> trackedTokenIds = tracked.stream().filter(id -> !kept.contains(id)).collect(Collectors.toSet());

        List<Permanent> tokens = new ArrayList<>();
        gameData.forEachBattlefield((playerId, battlefield) -> battlefield.stream()
                .filter(permanent -> trackedTokenIds.contains(permanent.getId()))
                .forEach(tokens::add));

        departureService.departNow(gameData, DepartureBatch.moving(tokens, Destination.exile()),
                DepartureService.Hooks.afterEach((intent, token, snapshot, leftFor) -> {
                    if (leftFor == Zone.EXILE) {
                        gameLogService.append(gameData, GameLog.cardThen(token.getCard(), " is exiled."));
                    }
                }));

        permanentRemovalService.removeOrphanedAuras(gameData);
    }
}
