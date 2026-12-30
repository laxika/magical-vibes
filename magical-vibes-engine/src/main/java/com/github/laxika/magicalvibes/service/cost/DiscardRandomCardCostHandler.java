package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link DiscardRandomCardCost}: discard {@code count} cards at random (Meteor Storm discards two), as one discard
 * event. Payable only with that many cards in hand; it takes no objects, as nobody chooses the cards.
 */
@Component
public class DiscardRandomCardCostHandler implements CostHandler<DiscardRandomCardCost> {

    private final HandCardPaymentSupport support;

    public DiscardRandomCardCostHandler(HandCardPaymentSupport support) {
        this.support = support;
    }

    @Override
    public Class<DiscardRandomCardCost> costType() {
        return DiscardRandomCardCost.class;
    }

    @Override
    public boolean canPay(CostContext context, DiscardRandomCardCost cost, int xValue) {
        return support.canDiscard(context) && support.handCards(context, null).size() >= cost.count();
    }

    @Override
    public CostObjects candidates(CostContext context, DiscardRandomCardCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, DiscardRandomCardCost cost, int xValue) {
        if (support.handCards(context, null).size() < cost.count()) {
            return Optional.of(GameText.plain("Must have " + cost.count()
                    + " cards to discard at random to activate ability"));
        }
        return check(context, cost, xValue, CostObjects.NONE);
    }

    @Override
    public boolean paidLast(DiscardRandomCardCost cost) {
        return true;
    }

    @Override
    public Optional<GameText> check(CostContext context, DiscardRandomCardCost cost, int xValue, CostObjects objects) {
        if (!canPay(context, cost, xValue)) {
            return Optional.of(GameText.plain("Must discard " + (cost.count() == 1 ? "a card" : cost.count() + " cards")
                    + " at random" + HandCardCostHandler.suffix(context)));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, DiscardRandomCardCost cost, int xValue, CostObjects objects) {
        List<Card> chosen = context.gameData().random.pickSome(support.handCards(context, null), cost.count());
        return PaidCost.ofCards(support.discard(context, chosen, true));
    }
}
