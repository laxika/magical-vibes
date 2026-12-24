package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfGraveyardCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link ExileTopCardOfGraveyardCost}: the payer's topmost graveyard card (of the required type, the cards above
 * it skipped) is exiled. There is no choice; with no such card the cost can't be paid.
 */
@Component
public class ExileTopCardOfGraveyardCostHandler implements CostHandler<ExileTopCardOfGraveyardCost> {

    private final GraveyardCardPaymentSupport support;
    private final GameQueryService gameQueryService;

    public ExileTopCardOfGraveyardCostHandler(GraveyardCardPaymentSupport support, GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<ExileTopCardOfGraveyardCost> costType() {
        return ExileTopCardOfGraveyardCost.class;
    }

    @Override
    public boolean canPay(CostContext context, ExileTopCardOfGraveyardCost cost, int xValue) {
        return top(context, cost) != null;
    }

    @Override
    public CostObjects candidates(CostContext context, ExileTopCardOfGraveyardCost cost, int xValue) {
        Card top = top(context, cost);
        return top == null ? CostObjects.NONE : CostObjects.graveyardCards(List.of(top));
    }

    @Override
    public Optional<GameText> check(CostContext context, ExileTopCardOfGraveyardCost cost, int xValue, CostObjects objects) {
        if (top(context, cost) == null) {
            return Optional.of(GameText.plain("No card in graveyard to exile"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, ExileTopCardOfGraveyardCost cost, int xValue, CostObjects objects) {
        Card top = top(context, cost);
        if (top == null) {
            throw new IllegalStateException("No card in graveyard to exile");
        }
        return PaidCost.ofCards(support.exile(context, List.of(top)));
    }

    /** The topmost (most recently put there) card of the payer's graveyard of the cost's type, or {@code null}. */
    private Card top(CostContext context, ExileTopCardOfGraveyardCost cost) {
        List<Card> graveyard = support.graveyardCards(context, context.payerId(), null);
        for (int i = graveyard.size() - 1; i >= 0; i--) {
            Card card = graveyard.get(i);
            if (cost.requiredType() == null
                    || gameQueryService.cardHasType(card, cost.requiredType(), context.gameData())) {
                return card;
            }
        }
        return null;
    }
}
