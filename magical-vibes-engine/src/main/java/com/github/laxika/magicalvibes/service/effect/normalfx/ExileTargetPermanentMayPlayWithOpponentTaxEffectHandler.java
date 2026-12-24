package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentMayPlayWithOpponentTaxEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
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
public class ExileTargetPermanentMayPlayWithOpponentTaxEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final ExileSupport exileSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTargetPermanentMayPlayWithOpponentTaxEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var exile = (ExileTargetPermanentMayPlayWithOpponentTaxEffect) effect;
        List<UUID> targetIds = entry.targetsForEffect(effect);
        if (targetIds.isEmpty() && entry.getTargetId() != null) {
            targetIds = List.of(entry.getTargetId());
        } else if (targetIds.isEmpty() && entry.getCard().getTargetGroups().size() == 1) {
            targetIds = entry.getTargetIds();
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
                    // A melded or merged permanent is exiled as several cards, each of which its owner may play
                    // (CR 713.8c, 731.3c).
                    for (Card exiledCard : target.cardsLeavingBattlefield()) {
                        UUID ownerId = gameQueryService.findExileOwnerById(gameData, exiledCard.getId());
                        if (ownerId != null) {
                            if (exile.opponentTax() > 0) {
                                exileSupport.grantPlayWhileExiledWithOpponentTax(
                                        gameData, exiledCard.getId(), ownerId, entry.getControllerId(), exile.opponentTax());
                            } else {
                                exileSupport.grantPlayWhileExiled(gameData, exiledCard.getId(), ownerId);
                            }
                            if (exile.castOnly()) {
                                gameData.updateExilePlayPermission(exiledCard.getId(),
                                        granted -> CastingPermissionService.castOnly(exiledCard, granted));
                            }
                            String ownerName = gameData.playerIdToName.get(ownerId);
                            String permissionText = (exile.castOnly() ? " may cast it" : " may play it") + " for as long as it remains exiled";
                            if (exile.opponentTax() > 0) {
                                permissionText += "; opponents pay {" + exile.opponentTax()
                                        + "} more to cast it this way";
                            }
                            gameLogService.append(gameData, GameLog.builder()
                                    .card(exiledCard)
                                    .text(" is exiled - " + ownerName + permissionText + ".")
                                    .build());
                        } else {
                            gameLogService.append(gameData, GameLog.cardThen(exiledCard, " is exiled."));
                        }
                        log.info("Game {} - {} exiled by {} (owner may play while exiled)",
                                gameData.id, exiledCard.getName(), entry.getCard().getName());
                    }
                }));

        permanentRemovalService.removeOrphanedAuras(gameData);
    }
}
