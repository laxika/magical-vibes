package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnSourceTransformedFromGraveyardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GraveyardTransformedReturnService;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnSourceTransformedFromGraveyardEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GraveyardTransformedReturnService graveyardTransformedReturnService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnSourceTransformedFromGraveyardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // Of the cards a melded or merged permanent became, only a double-faced one can return transformed.
        boolean severalCards = !entry.sourceComponentsThatLeft().isEmpty();
        List<Card> cards = !severalCards ? List.of(entry.getSourceObjectCard())
                : entry.sourceComponentsThatLeft().stream().filter(card -> card.getTransformedFace() != null).toList();
        List<UUID> stayed = entry.sourceCardIdsInGraveyardStay(gameData);
        for (Card card : cards) {
            returnTransformed(gameData, entry, effect, card, stayed.contains(card.getId()));
        }
    }

    private void returnTransformed(GameData gameData, StackEntry entry, CardEffect effect, Card card, boolean stayed) {
        UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        if (ownerId == null || !stayed) {
            gameLogService.append(gameData, GameLog.cardThen(card, " is no longer in a graveyard; it doesn't return."));
            log.info("Game {} - Transformed return for {} fizzles (not in a graveyard)", gameData.id, card.getName());
            return;
        }
        ReturnSourceTransformedFromGraveyardEffect returnEffect =
                (ReturnSourceTransformedFromGraveyardEffect) effect;
        graveyardTransformedReturnService.returnTransformed(
                gameData,
                card.getId(),
                ownerId,
                returnEffect.underOwnersControl() ? ownerId : entry.getControllerId(),
                entry.getControllerId(),
                null,
                returnEffect.tapped(),
                returnEffect.enteringCounterType(),
                returnEffect.enteringCounterCount());
    }
}
