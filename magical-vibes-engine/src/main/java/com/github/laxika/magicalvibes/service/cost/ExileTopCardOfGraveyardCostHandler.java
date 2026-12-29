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
        return top(context, cost).size() == cost.count();
    }

    @Override
    public CostObjects candidates(CostContext context, ExileTopCardOfGraveyardCost cost, int xValue) {
        return CostObjects.graveyardCards(top(context, cost));
    }

    @Override
    public int cardsTaken(ExileTopCardOfGraveyardCost cost, int xValue) {
        return cost.count();
    }

    @Override
    public Optional<GameText> check(CostContext context, ExileTopCardOfGraveyardCost cost, int xValue, CostObjects objects) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain(cannotPay(cost)));
    }

    @Override
    public PaidCost pay(CostContext context, ExileTopCardOfGraveyardCost cost, int xValue, CostObjects objects) {
        List<Card> top = top(context, cost);
        if (top.size() < cost.count()) {
            throw new IllegalStateException(cannotPay(cost));
        }
        return PaidCost.ofCards(support.exile(context, top));
    }

    private static String cannotPay(ExileTopCardOfGraveyardCost cost) {
        return cost.count() == 1 ? "No card in graveyard to exile"
                : "Must exile the top " + cost.count() + " matching cards of your graveyard";
    }

    /**
     * The topmost (most recently put there) cards of the payer's graveyard that match the cost, the top one first: as
     * many as it takes, or fewer when it hasn't that many.
     */
    private List<Card> top(CostContext context, ExileTopCardOfGraveyardCost cost) {
        return support.graveyardCards(context, context.payerId(), cost.predicate()).reversed().stream()
                .filter(card -> cost.requiredType() == null
                        || gameQueryService.cardHasType(card, cost.requiredType(), context.gameData()))
                .limit(cost.count()).toList();
    }
}
