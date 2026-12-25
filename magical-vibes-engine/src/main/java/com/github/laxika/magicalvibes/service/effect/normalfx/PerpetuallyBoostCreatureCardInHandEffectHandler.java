package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PerpetualCardChange;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCreatureCardInHandEffect;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.IntStream;

/** Begins the mandatory choice to perpetually modify a card in hand that matches the filter. */
@Component
@RequiredArgsConstructor
public class PerpetuallyBoostCreatureCardInHandEffectHandler implements NormalEffectHandlerBean {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PerpetuallyBoostCreatureCardInHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        PerpetuallyBoostCreatureCardInHandEffect boost =
                (PerpetuallyBoostCreatureCardInHandEffect) effect;
        List<Card> hand = gameData.playerHands.get(entry.getControllerId());
        if (hand == null) {
            return;
        }

        List<Integer> creatureIndices = IntStream.range(0, hand.size())
                .filter(index -> predicateEvaluationService.matchesCardPredicate(
                        hand.get(index), boost.cardFilter(), null, gameData, entry.getControllerId()))
                .boxed()
                .toList();
        if (creatureIndices.isEmpty()) {
            return;
        }

        interactionHandlerRegistry.begin(gameData, PendingInteraction.HandCardPick.fromOwnHand(
                entry.getControllerId(), creatureIndices,
                "Choose a matching card in your hand.",
                new CardChoiceContext.ChangePerpetually(
                        new PerpetualCardChange.Boost(boost.powerBoost(), boost.toughnessBoost()),
                        new PerpetualCardChange.GainKeywords(boost.keywords()))));
    }
}
