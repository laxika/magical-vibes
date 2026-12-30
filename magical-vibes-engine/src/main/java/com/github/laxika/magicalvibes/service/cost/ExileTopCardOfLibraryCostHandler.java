package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfLibraryCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pays {@link ExileTopCardOfLibraryCost}: the payer exiles the top N cards of their library together, one batch of
 * exiles, so a "whenever one or more cards are put into exile from your library" ability triggers once (CR 603.2c).
 * With fewer cards in the library the cost can't be paid (CR 118.3). When the cost remembers the card, the last one
 * exiled is imprinted on the cost's source for its effect to look at (Storm Elemental).
 */
@Component
public class ExileTopCardOfLibraryCostHandler implements CostHandler<ExileTopCardOfLibraryCost> {

    private final ExileService exileService;
    private final GameLogService gameLogService;

    public ExileTopCardOfLibraryCostHandler(@Lazy ExileService exileService, @Lazy GameLogService gameLogService) {
        this.exileService = exileService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<ExileTopCardOfLibraryCost> costType() {
        return ExileTopCardOfLibraryCost.class;
    }

    @Override
    public boolean canPay(CostContext context, ExileTopCardOfLibraryCost cost, int xValue) {
        return context.gameData().playerDecks.getOrDefault(context.payerId(), List.of()).size() >= cost.count();
    }

    @Override
    public CostObjects candidates(CostContext context, ExileTopCardOfLibraryCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> check(CostContext context, ExileTopCardOfLibraryCost cost, int xValue, CostObjects objects) {
        if (!canPay(context, cost, xValue)) {
            return Optional.of(GameText.plain("Not enough cards in library to exile (need " + cost.count() + ")"));
        }
        return Optional.empty();
    }

    @Override
    public boolean paidLast(ExileTopCardOfLibraryCost cost) {
        return true;
    }

    @Override
    public PaidCost pay(CostContext context, ExileTopCardOfLibraryCost cost, int xValue, CostObjects objects) {
        GameActionException.throwIfPresent(check(context, cost, xValue, objects));
        GameData gameData = context.gameData();
        List<Card> deck = gameData.playerDecks.get(context.payerId());
        List<Card> exiled = new ArrayList<>(deck.subList(0, cost.count()));
        deck.subList(0, cost.count()).clear();
        gameData.runAsSingleCardExileBatch(() -> exiled.forEach(card ->
                exileService.exileCard(gameData, context.payerId(), card)));
        if (cost.imprintOnSource() && context.source() != null && !exiled.isEmpty()) {
            gameData.setImprintedCard(context.source(), exiled.getLast());
        }
        for (Card card : exiled) {
            gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                    .text(context.payer().getUsername() + " exiles ")
                    .card(card)
                    .text(" from the top of their library")).build());
        }
        return PaidCost.ofCards(exiled);
    }
}
