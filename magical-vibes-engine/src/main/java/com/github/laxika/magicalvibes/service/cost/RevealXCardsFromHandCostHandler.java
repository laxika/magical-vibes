package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CountWords;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.effect.RevealXCardsFromHandCost;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/**
 * Pays {@link RevealXCardsFromHandCost}: exactly X cards of its payer's hand that match the cost's filter are revealed
 * to every player and stay in the hand (Martyr of Sands).
 */
@Component
public class RevealXCardsFromHandCostHandler implements CostHandler<RevealXCardsFromHandCost> {

    private final PredicateEvaluationService predicateEvaluationService;
    private final CardRevealService cardRevealService;
    private final GameLogService gameLogService;

    public RevealXCardsFromHandCostHandler(@Lazy PredicateEvaluationService predicateEvaluationService,
                                           @Lazy CardRevealService cardRevealService,
                                           @Lazy GameLogService gameLogService) {
        this.predicateEvaluationService = predicateEvaluationService;
        this.cardRevealService = cardRevealService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<RevealXCardsFromHandCost> costType() {
        return RevealXCardsFromHandCost.class;
    }

    @Override
    public boolean canPay(CostContext context, RevealXCardsFromHandCost cost, int xValue) {
        return xValue >= 0 && candidates(context, cost, xValue).handCards().size() >= xValue;
    }

    /** The cards of the payer's hand that match the cost's filter. */
    @Override
    public CostObjects candidates(CostContext context, RevealXCardsFromHandCost cost, int xValue) {
        GameData gameData = context.gameData();
        return CostObjects.handCards(gameData.playerHands.getOrDefault(context.payerId(), List.of()).stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, cost.filter(), null, gameData, context.payerId()))
                .toList());
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, RevealXCardsFromHandCost cost, int xValue) {
        return Optional.of(CostQuestion.exactly(xValue, candidates(context, cost, xValue),
                xValue == 1 ? "a card" : CountWords.of(xValue) + " cards", "to reveal from your hand"));
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, RevealXCardsFromHandCost cost, int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain("Not enough matching cards in hand to reveal (need " + xValue + ", have "
                + candidates(context, cost, xValue).handCards().size() + ")"));
    }

    @Override
    public Optional<GameText> check(CostContext context, RevealXCardsFromHandCost cost, int xValue, CostObjects objects) {
        List<Card> chosen = objects.handCards();
        if (chosen.size() != xValue || new HashSet<>(chosen).size() != chosen.size()) {
            return Optional.of(GameText.plain("Must select exactly " + xValue + " cards to reveal"));
        }
        if (!candidates(context, cost, xValue).handCards().containsAll(chosen)) {
            return Optional.of(GameText.plain("Selected card is not a valid hand reveal cost"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, RevealXCardsFromHandCost cost, int xValue, CostObjects objects) {
        List<Card> revealed = objects.handCards();
        if (revealed.isEmpty()) {
            return PaidCost.NOTHING;
        }
        GameData gameData = context.gameData();
        GameLog.Builder line = GameLog.builder().text(context.payer().getUsername() + " reveals ");
        for (int i = 0; i < revealed.size(); i++) {
            if (i > 0) {
                line.text(", ");
            }
            line.card(revealed.get(i));
        }
        gameLogService.append(gameData, line.text(" as a cost.").build());
        cardRevealService.revealToAllPlayers(gameData, context.payerId(), GameEventFact.RevealZone.HAND, revealed);
        return PaidCost.NOTHING;
    }
}
