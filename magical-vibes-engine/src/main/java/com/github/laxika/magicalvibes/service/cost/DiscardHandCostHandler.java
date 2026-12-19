package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.DiscardHandCost;
import org.springframework.stereotype.Component;

/**
 * Pays {@link DiscardHandCost}: discard the whole hand as one discard event, so a "whenever you discard one or more
 * cards" ability triggers once. An empty hand pays it; only a discard an opponent's effect can't cause is unpayable.
 */
@Component
public class DiscardHandCostHandler implements CostHandler<DiscardHandCost> {

    private final HandCardPaymentSupport support;

    public DiscardHandCostHandler(HandCardPaymentSupport support) {
        this.support = support;
    }

    @Override
    public Class<DiscardHandCost> costType() {
        return DiscardHandCost.class;
    }

    @Override
    public boolean canPay(CostContext context, DiscardHandCost cost, int xValue) {
        return support.canDiscard(context);
    }

    @Override
    public CostObjects candidates(CostContext context, DiscardHandCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public void validate(CostContext context, DiscardHandCost cost, int xValue, CostObjects objects) {
        if (!canPay(context, cost, xValue)) {
            throw new IllegalStateException("Can't be caused to discard");
        }
    }

    @Override
    public PaidCost pay(CostContext context, DiscardHandCost cost, int xValue, CostObjects objects) {
        return PaidCost.ofCards(support.discardHand(context));
    }
}
