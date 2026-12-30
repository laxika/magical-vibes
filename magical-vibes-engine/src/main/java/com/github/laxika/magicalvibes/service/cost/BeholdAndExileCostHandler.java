package com.github.laxika.magicalvibes.service.cost;

import java.util.Optional;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import org.springframework.stereotype.Component;



/**
 * Pays {@link BeholdAndExileCost}: the permanent or hand card beheld (CR 701.4a) is exiled. The spell remembers it, for
 * what it becomes to return.
 */
@Component
public class BeholdAndExileCostHandler extends PermanentOrHandCardCostHandler<BeholdAndExileCost> {

    public BeholdAndExileCostHandler(PermanentMovePaymentSupport permanents, HandCardPaymentSupport hand) {
        super(permanents, hand);
    }

    @Override
    public Class<BeholdAndExileCost> costType() {
        return BeholdAndExileCost.class;
    }

    @Override
    protected PermanentPredicate permanentFilter(BeholdAndExileCost cost) {
        return new PermanentHasSubtypePredicate(cost.subtype());
    }

    @Override
    protected CardPredicate cardFilter(BeholdAndExileCost cost) {
        return new CardSubtypePredicate(cost.subtype());
    }

    @Override
    protected String demand(BeholdAndExileCost cost) {
        return "behold " + cost.phrase();
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, BeholdAndExileCost cost, int xValue) {
        return Optional.of(CostQuestion.exactly(1, candidates(context, cost, xValue), cost.phrase(),
                "to behold and exile"));
    }

    @Override
    public PaidCost pay(CostContext context, BeholdAndExileCost cost, int xValue, CostObjects objects) {
        if (!objects.handCards().isEmpty()) {
            return PaidCost.ofCards(hand.exile(context, objects.handCards()));
        }
        return permanents.move(context, permanents.permanents(context.gameData(), objects.permanentIds()),
                PermanentMovePaymentSupport.MoveTo.EXILE, null);
    }
}
