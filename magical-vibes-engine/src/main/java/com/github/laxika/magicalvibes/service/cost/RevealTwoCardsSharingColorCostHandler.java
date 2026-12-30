package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.effect.RevealTwoCardsSharingColorCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pays {@link RevealTwoCardsSharingColorCost}: two cards of its payer's hand that share a color are revealed and stay
 * in the hand (Illuminated Folio); a colorless card shares no color.
 */
@Component
public class RevealTwoCardsSharingColorCostHandler implements CostHandler<RevealTwoCardsSharingColorCost> {

    private final GameLogService gameLogService;

    public RevealTwoCardsSharingColorCostHandler(@Lazy GameLogService gameLogService) {
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<RevealTwoCardsSharingColorCost> costType() {
        return RevealTwoCardsSharingColorCost.class;
    }

    @Override
    public boolean canPay(CostContext context, RevealTwoCardsSharingColorCost cost, int xValue) {
        return !pairs(context).isEmpty();
    }

    /** The cards of the payer's hand that share a color with another card there. */
    @Override
    public CostObjects candidates(CostContext context, RevealTwoCardsSharingColorCost cost, int xValue) {
        Set<Card> cards = new LinkedHashSet<>();
        pairs(context).forEach(cards::addAll);
        return CostObjects.handCards(List.copyOf(cards));
    }

    /** Every two cards of the payer's hand that share a color, in hand order. */
    private static List<List<Card>> pairs(CostContext context) {
        GameData gameData = context.gameData();
        List<Card> hand = gameData.playerHands.getOrDefault(context.payerId(), List.of());
        List<List<Card>> pairs = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            Set<CardColor> colors = gameData.colorsOf(hand.get(i));
            for (int j = i + 1; j < hand.size(); j++) {
                if (gameData.colorsOf(hand.get(j)).stream().anyMatch(colors::contains)) {
                    pairs.add(List.of(hand.get(i), hand.get(j)));
                }
            }
        }
        return pairs;
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, RevealTwoCardsSharingColorCost cost, int xValue) {
        return Optional.of(CostQuestion.exactly(2, candidates(context, cost, xValue), "two cards that share a color",
                "to reveal from your hand"));
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, RevealTwoCardsSharingColorCost cost, int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain("Must reveal two cards that share a color to activate ability"));
    }

    @Override
    public Optional<GameText> check(CostContext context, RevealTwoCardsSharingColorCost cost, int xValue,
                                    CostObjects objects) {
        List<Card> chosen = objects.handCards();
        if (chosen.size() != 2 || chosen.get(0) == chosen.get(1)) {
            return Optional.of(GameText.plain("Must reveal exactly two cards that share a color"));
        }
        if (pairs(context).stream().noneMatch(pair -> pair.containsAll(chosen))) {
            return Optional.of(GameText.plain("Must reveal two cards that share a color"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, RevealTwoCardsSharingColorCost cost, int xValue, CostObjects objects) {
        List<Card> pair = objects.handCards();
        if (pair.size() == 2) {
            gameLogService.append(context.gameData(), GameLog.builder()
                    .text(context.payer().getUsername() + " reveals ")
                    .card(pair.get(0))
                    .text(" and ")
                    .card(pair.get(1))
                    .text(" as a cost.")
                    .build());
        }
        return PaidCost.NOTHING;
    }
}
