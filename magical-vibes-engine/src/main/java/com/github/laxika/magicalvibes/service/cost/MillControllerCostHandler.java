package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MillControllerCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link MillControllerCost} ("mill N cards"): the payer mills that many cards as one mill, with its replacements
 * and its "one or more cards are milled" events, which the mill logs. A player can't pay a cost that mills more cards
 * than their library has (CR 701.17b). The payment remembers every card the mill moved, those a replacement sent
 * elsewhere too ("the milled card": Charmed Pendant).
 */
@Component
public class MillControllerCostHandler implements CostHandler<MillControllerCost> {

    private final GraveyardService graveyardService;

    public MillControllerCostHandler(@Lazy GraveyardService graveyardService) {
        this.graveyardService = graveyardService;
    }

    @Override
    public Class<MillControllerCost> costType() {
        return MillControllerCost.class;
    }

    @Override
    public boolean canPay(CostContext context, MillControllerCost cost, int xValue) {
        return context.gameData().playerDecks.getOrDefault(context.payerId(), List.of()).size() >= cost.count();
    }

    @Override
    public CostObjects candidates(CostContext context, MillControllerCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> check(CostContext context, MillControllerCost cost, int xValue, CostObjects objects) {
        if (!canPay(context, cost, xValue)) {
            return Optional.of(GameText.plain("Not enough cards in library to mill (need " + cost.count() + ")"));
        }
        return Optional.empty();
    }

    @Override
    public boolean paidLast(MillControllerCost cost) {
        return true;
    }

    @Override
    public PaidCost pay(CostContext context, MillControllerCost cost, int xValue, CostObjects objects) {
        List<Card> milled = graveyardService.resolveMillPlayerAndReturnAllMilledCards(context.gameData(),
                context.payerId(), cost.count());
        return PaidCost.ofCards(milled);
    }
}
