package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CountWords;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link RevealCardFromHandCost}: one card of its payer's hand that matches the cost's filter is revealed to every
 * player and stays in the hand. Its mana value or power becomes the X when the cost tracks it.
 */
@Component
public class RevealCardFromHandCostHandler implements CostHandler<RevealCardFromHandCost> {

    private final HandCardPaymentSupport support;
    private final GameQueryService gameQueryService;
    private final CardRevealService cardRevealService;
    private final GameLogService gameLogService;

    public RevealCardFromHandCostHandler(HandCardPaymentSupport support, @Lazy GameQueryService gameQueryService,
                                         @Lazy CardRevealService cardRevealService,
                                         @Lazy GameLogService gameLogService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
        this.cardRevealService = cardRevealService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<RevealCardFromHandCost> costType() {
        return RevealCardFromHandCost.class;
    }

    @Override
    public boolean canPay(CostContext context, RevealCardFromHandCost cost, int xValue) {
        return cost.optional() || !candidates(context, cost, xValue).isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, RevealCardFromHandCost cost, int xValue) {
        return CostObjects.handCards(support.handCards(context, cost.predicate()));
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, RevealCardFromHandCost cost, int xValue) {
        return Optional.of(CostQuestion.between(cost.optional() ? 0 : 1, 1, candidates(context, cost, xValue),
                cost.label() == null ? "a card" : CountWords.withArticle(cost.label() + " card"),
                "to reveal from your hand"));
    }

    @Override
    public Optional<GameText> check(CostContext context, RevealCardFromHandCost cost, int xValue, CostObjects objects) {
        List<Card> chosen = objects.handCards();
        if (chosen.isEmpty() && cost.optional()) {
            return Optional.empty();
        }
        String label = cost.label() != null ? cost.label() + " card" : "a card";
        if (chosen.size() != 1) {
            return Optional.of(GameText.plain("Must reveal " + label + HandCardCostHandler.suffix(context)));
        }
        return candidates(context, cost, xValue).handCards().contains(chosen.getFirst()) ? Optional.empty()
                : Optional.of(GameText.plain("Revealed card must be " + label));
    }

    @Override
    public PaidCost pay(CostContext context, RevealCardFromHandCost cost, int xValue, CostObjects objects) {
        if (objects.handCards().isEmpty()) {
            return PaidCost.NOTHING;
        }
        GameData gameData = context.gameData();
        Card revealed = objects.handCards().getFirst();
        reveal(context, List.of(revealed), cardRevealService, gameLogService);
        return new PaidCost(List.of(revealed), List.of(), xValueOf(gameData, cost, revealed));
    }

    /** Reveals {@code cards} of the payer's hand to every player as a cost's payment, each logged. */
    static void reveal(CostContext context, List<Card> cards, CardRevealService cardRevealService,
                       GameLogService gameLogService) {
        if (cards.isEmpty()) {
            return;
        }
        for (Card card : cards) {
            gameLogService.append(context.gameData(), context.endLogLine(GameLog.builder()
                    .text(context.payer().getUsername() + " reveals ").card(card).text(" from their hand")).build());
        }
        cardRevealService.revealToAllPlayers(context.gameData(), context.payerId(), GameEventFact.RevealZone.HAND,
                cards);
    }

    private Integer xValueOf(GameData gameData, RevealCardFromHandCost cost, Card revealed) {
        if (cost.trackPower()) {
            Integer power = gameQueryService.getEffectiveCardPower(gameData, revealed);
            return power == null ? 0 : Math.max(0, power);
        }
        return cost.trackManaValue() ? gameData.manaValueOf(revealed) : null;
    }
}
