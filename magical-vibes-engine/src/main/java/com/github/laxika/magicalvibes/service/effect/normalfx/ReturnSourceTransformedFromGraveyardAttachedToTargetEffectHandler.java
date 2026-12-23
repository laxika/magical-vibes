package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnSourceTransformedFromGraveyardAttachedToTargetEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GraveyardTransformedReturnService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnSourceTransformedFromGraveyardAttachedToTargetEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GraveyardTransformedReturnService graveyardTransformedReturnService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnSourceTransformedFromGraveyardAttachedToTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ReturnSourceTransformedFromGraveyardAttachedToTargetEffect) effect;
        UUID hostId = entry.getTargetId();
        boolean legalHost = switch (e.host()) {
            case OPPONENT -> hostId != null && gameData.playerIds.contains(hostId);
            case CREATURE_OR_PLANESWALKER_AN_OPPONENT_CONTROLS -> isOpponentsCreatureOrPlaneswalker(gameData, entry, hostId);
        };
        if (!legalHost) {
            if (e.host() != ReturnSourceTransformedFromGraveyardAttachedToTargetEffect.Host.OPPONENT) {
                gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                        "'s ability fizzles (no legal permanent to attach to)."));
            }
            log.info("Game {} - {} fizzles, attach target missing or illegal", gameData.id, entry.getCard().getName());
            return;
        }

        Card card = entry.getSourceObjectCard();
        UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        if (ownerId == null || !entry.isSourceCardGraveyardStay(gameData.graveyardEntryVersion(card.getId()))) {
            gameLogService.append(gameData, GameLog.cardThen(card, " is no longer in a graveyard; it doesn't return."));
            log.info("Game {} - Transformed return for {} fizzles (not in a graveyard)", gameData.id, card.getName());
            return;
        }
        graveyardTransformedReturnService.returnTransformed(
                gameData, card.getId(), ownerId, entry.getControllerId(), entry.getControllerId(), hostId);
    }

    private boolean isOpponentsCreatureOrPlaneswalker(GameData gameData, StackEntry entry, UUID hostId) {
        Permanent host = hostId == null ? null : gameQueryService.findPermanentById(gameData, hostId);
        if (host == null || entry.getControllerId() == null) {
            return false;
        }
        return (gameQueryService.isCreature(gameData, host) || gameQueryService.isPlaneswalker(gameData, host))
                && !entry.getControllerId().equals(gameData.findControllerOf(host));
    }
}
