package com.github.laxika.magicalvibes.service.cost;

import java.util.Optional;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import org.springframework.stereotype.Component;

/**
 * Pays {@link ExileCardFromHandCost}: exile cards from hand, an exact number or (a spell's optional cost) any number.
 */
@Component
public class ExileCardFromHandCostHandler extends HandCardCostHandler<ExileCardFromHandCost> {

    public ExileCardFromHandCostHandler(HandCardPaymentSupport support) {
        super(support);
    }

    @Override
    public Class<ExileCardFromHandCost> costType() {
        return ExileCardFromHandCost.class;
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, ExileCardFromHandCost cost, int xValue) {
        return cost.anyNumberForm()
                ? Optional.of(CostQuestion.anyNumber(candidates(context, cost, xValue), "cards",
                "to exile from your hand, each reducing the cost by {" + cost.genericReductionPerCard() + "},"))
                : super.question(context, cost, xValue);
    }
}
