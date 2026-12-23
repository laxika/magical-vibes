package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealHandAndDiscardDuplicateNonlandCardsEffect;
import com.github.laxika.magicalvibes.service.CardRevealService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link RevealHandAndDiscardDuplicateNonlandCardsEffect} from the target player's
 * revealed hand. Duplicate names are determined before any card is discarded, so every matching
 * nonland card is discarded.
 */
@Component
@RequiredArgsConstructor
public class RevealHandAndDiscardDuplicateNonlandCardsEffectHandler implements NormalEffectHandlerBean {

    private final CardRevealService cardRevealService;
    private final GameQueryService gameQueryService;
    private final PlayerInteractionSupport playerInteractionSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RevealHandAndDiscardDuplicateNonlandCardsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID targetPlayerId = entry.getTargetId();
        cardRevealService.revealHandToAllPlayers(gameData, targetPlayerId);

        List<Card> hand = gameData.playerHands.get(targetPlayerId);
        if (hand == null || hand.isEmpty()) {
            return;
        }

        gameData.discardCausedByOpponent = !targetPlayerId.equals(entry.getControllerId());
        if (gameData.discardCausedByOpponent && gameQueryService.isDiscardPrevented(gameData, targetPlayerId)) {
            return;
        }

        List<Card> toDiscard = new ArrayList<>();
        for (Card card : hand) {
            if (!card.hasType(CardType.LAND) && hand.stream()
                    .anyMatch(other -> other != card && CardNames.share(card, other))) {
                toDiscard.add(card);
            }
        }
        playerInteractionSupport.discardCards(gameData, targetPlayerId, toDiscard);
    }
}
