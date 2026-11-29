package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.PendingGraveyardReturnChoice;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerReturnsCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class EachPlayerReturnsCardsFromGraveyardToHandEffectHandler implements NormalEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final GraveyardReturnSupport graveyardReturnSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EachPlayerReturnsCardsFromGraveyardToHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var returnEffect = (EachPlayerReturnsCardsFromGraveyardToHandEffect) effect;
        if (returnEffect.maxCount() <= 0) {
            return;
        }

        for (UUID playerId : apnapOrder(gameData)) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null || graveyard.isEmpty()) {
                continue;
            }

            List<Card> matching = new ArrayList<>();
            for (Card card : graveyard) {
                if (predicateEvaluationService.matchesCardPredicate(card, returnEffect.filter(), null, gameData)) {
                    matching.add(card);
                }
            }
            if (matching.isEmpty()) {
                continue;
            }

            gameData.pendingGraveyardReturnQueue.add(new PendingGraveyardReturnChoice(
                    playerId, returnEffect.maxCount(), returnEffect.filter(),
                    GraveyardChoiceDestination.HAND, true, false, false));

        }

        if (!gameData.pendingGraveyardReturnQueue.isEmpty()) {
            gameData.holdGraveyardHandReturns = true;
            graveyardReturnSupport.beginNextGraveyardReturnFromQueue(gameData);
        }
    }

    private List<UUID> apnapOrder(GameData gameData) {
        List<UUID> order = new ArrayList<>();
        UUID activePlayerId = gameData.activePlayerId;
        if (activePlayerId != null) {
            order.add(activePlayerId);
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(activePlayerId)) {
                order.add(playerId);
            }
        }
        return order;
    }
}
