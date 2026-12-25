package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExchangeCardFromOutsideGameWithHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/** Resolves the first choice of a card exchange between outside the game and the hand. */
@Component
@RequiredArgsConstructor
public class ExchangeCardFromOutsideGameWithHandEffectHandler implements ChosenCardsEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExchangeCardFromOutsideGameWithHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ExchangeCardFromOutsideGameWithHandEffect exchange =
                (ExchangeCardFromOutsideGameWithHandEffect) effect;
        UUID controllerId = entry.getControllerId();
        List<Card> matchingCards = com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, controllerId).stream()
                .filter(card -> exchange.filter() == null
                        || predicateEvaluationService.matchesCardPredicate(
                        card, exchange.filter(), null, gameData, controllerId))
                .toList();
        if (matchingCards.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(controllerId) + " finds no "
                            + CardPredicateUtils.describeFilter(exchange.filter())
                            + " card outside the game."));
            return;
        }

        String description = CardPredicateUtils.describeFilter(exchange.filter());
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(1, controllerId, matchingCards,
                GameText.plain("You may reveal a " + description + (description.endsWith("card") ? "" : " card")
                        + " you own from outside the game to exchange with a card in your hand."),
                new CardChoiceContext.ForEffect(exchange)));
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        if (cards.isEmpty()) {
            return Epilogue.FINISH;
        }
        UUID playerId = player.getId();
        gameLogService.append(gameData, GameLog.textCardText(
                gameData.playerIdToName.get(playerId) + " reveals ", cards.getFirst(), " from outside the game."));
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        if (hand.isEmpty()) {
            return Epilogue.FINISH;
        }
        interactionHandlerRegistry.begin(gameData, PendingInteraction.HandCardPick.fromOwnHand(
                playerId, IntStream.range(0, hand.size()).boxed().toList(),
                "Choose a card in your hand to exchange with the revealed card.",
                new CardChoiceContext.ExchangeWithOutsideGameCard(cards.getFirst())));
        return Epilogue.NEXT_PROMPT;
    }
}
