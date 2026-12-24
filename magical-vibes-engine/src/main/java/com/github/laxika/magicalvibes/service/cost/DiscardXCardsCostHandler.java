package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Pays {@link DiscardXCardsCost}: discard X cards, X announced with the spell (Abandon Hope). The random form picks the
 * cards itself at random, so it takes no objects; both discard as one event.
 */
@Component
public class DiscardXCardsCostHandler extends HandCardCostHandler<DiscardXCardsCost> {

    public DiscardXCardsCostHandler(HandCardPaymentSupport support) {
        super(support);
    }

    @Override
    public Class<DiscardXCardsCost> costType() {
        return DiscardXCardsCost.class;
    }

    @Override
    public CostObjects candidates(CostContext context, DiscardXCardsCost cost, int xValue) {
        return cost.randomSelection() ? CostObjects.NONE : super.candidates(context, cost, xValue);
    }

    @Override
    public Optional<GameText> check(CostContext context, DiscardXCardsCost cost, int xValue, CostObjects objects) {
        if (!cost.randomSelection()) {
            return super.check(context, cost, xValue, objects);
        }
        if (xValue > 0 && (eligible(context, cost, xValue).size() < xValue || !support.canDiscard(context))) {
            return Optional.of(GameText.plain("Must discard " + xValue + " card" + (xValue == 1 ? "" : "s")
                    + " at random" + suffix(context)));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, DiscardXCardsCost cost, int xValue, CostObjects objects) {
        if (!cost.randomSelection()) {
            return super.pay(context, cost, xValue, objects);
        }
        List<Card> pool = new ArrayList<>(eligible(context, cost, xValue));
        List<Card> chosen = new ArrayList<>();
        for (int i = 0; i < xValue && !pool.isEmpty(); i++) {
            chosen.add(pool.remove(ThreadLocalRandom.current().nextInt(pool.size())));
        }
        return paid(context, cost, move(context, cost, chosen, true));
    }
}
