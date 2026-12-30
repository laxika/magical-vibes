package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PerpetualCardChange;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardFromHandAndApplyPerpetualBlitzEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Begins the choice to perpetually grant blitz to a creature card in hand without blitz: none of its alternative costs
 * ({@code CastGrants.handAlternativeCosts}: printed, perpetually gained or granted by a permanent) is blitz.
 */
@Component
@RequiredArgsConstructor
public class ChooseCardFromHandAndApplyPerpetualBlitzEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseCardFromHandAndApplyPerpetualBlitzEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        List<Card> hand = gameData.playerHands.getOrDefault(entry.getControllerId(), List.of());
        List<Integer> validIndices = IntStream.range(0, hand.size())
                .filter(index -> isEligible(gameData, entry, hand.get(index)))
                .boxed()
                .toList();
        if (validIndices.isEmpty()) {
            return;
        }

        interactionHandlerRegistry.begin(gameData, PendingInteraction.HandCardPick.fromOwnHand(
                entry.getControllerId(), validIndices,
                "Choose a creature card in your hand. It perpetually gains blitz.",
                new CardChoiceContext.ChangePerpetually(new PerpetualCardChange.GainBlitz())));
    }

    private boolean isEligible(GameData gameData, StackEntry entry, Card card) {
        return gameQueryService.cardHasType(card, CardType.CREATURE, gameData)
                && gameData.baseManaCostOf(card) != null
                && gameQueryService.castGrants().handAlternativeCosts(gameData, entry.getControllerId(), card, null).stream()
                        .noneMatch(cost -> cost.cast().blitz());
    }
}
