package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AllowCastCardsExiledWithSourceUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class AllowCastCardsExiledWithSourceUntilEndOfTurnEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AllowCastCardsExiledWithSourceUntilEndOfTurnEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (AllowCastCardsExiledWithSourceUntilEndOfTurnEffect) effect;
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId == null) return;

        UUID grantId = UUID.randomUUID();
        if (e.targetSpecificCard()) {
            ExiledCardEntry target = entry.getTargetId() == null
                    ? null : gameData.findExiledCard(entry.getTargetId());
            if (target == null || !target.exiledWith(sourcePermanentId, entry.getCard())
                    || e.ownOnly() && !entry.getControllerId().equals(target.ownerId())
                    || !CastingPermissionService.permissionReaches(predicateEvaluationService, gameData,
                            target.card(), e.castOnly(), e.filter())) {
                return;
            }
            gameData.grantExileCastPermission(new GameData.ExileCastPermission(
                    grantId, sourcePermanentId, entry.getControllerId(), target.card().getId(),
                    e.withoutPayingManaCost(), e.putOnBottomOfOwnersLibrary(), false, e.castOnly(), e.filter()));
        } else {
            gameData.grantExileCastWildcardPermission(new GameData.ExileCastWildcardPermission(
                    grantId, sourcePermanentId, entry.getCard().getId(), entry.getCard().getCopyScopeId(),
                    entry.getControllerId(), e.ownOnly(), e.filter(), e.withoutPayingManaCost(),
                    e.putOnBottomOfOwnersLibrary(), e.castOnly()));
        }

        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(entry.getControllerId())
                + " may cast a card exiled with " + entry.getCard().getName()
                + " until end of turn."));
        log.info("Game {} - {} may cast a card exiled with {} until end of turn",
                gameData.id, gameData.playerIdToName.get(entry.getControllerId()), entry.getCard().getName());
    }
}
