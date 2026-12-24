package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.action.PendingExileReturn;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilOpponentBecomesMonarchEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExileTargetPermanentUntilOpponentBecomesMonarchEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTargetPermanentUntilOpponentBecomesMonarchEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        if (controllerId == null) {
            return;
        }

        List<UUID> targetIds = entry.targetsForEffect(effect);
        if (targetIds.isEmpty() && entry.getTargetId() != null) {
            targetIds = List.of(entry.getTargetId());
        }

        List<Permanent> targets = targetIds.stream()
                .map(targetId -> gameQueryService.findPermanentById(gameData, targetId))
                .filter(Objects::nonNull)
                .toList();
        departureService.departNow(gameData, DepartureBatch.moving(targets, Destination.exile()),
                DepartureService.Hooks.afterEach((intent, target, snapshot, leftFor) -> {
                    if (leftFor != Zone.EXILE) {
                        return;
                    }
                    for (PendingExileReturn exileReturn : PendingExileReturn.ofEach(
                            target.cardsLeavingBattlefield(), snapshot.ownerId())) {
                        gameData.addExileReturnOnOpponentBecomesMonarch(controllerId, exileReturn);
                    }
                    Card card = target.getOriginalCard();
                    gameLogService.append(gameData, GameLog.cardTextCard(
                            card, " is exiled by ", entry.getCard(), " until an opponent becomes the monarch."));
                    log.info("Game {} - {} exiles {} until an opponent becomes the monarch",
                            gameData.id, entry.getCard().getName(), card.getName());
                }));

        permanentRemovalService.removeOrphanedAuras(gameData);
    }
}
