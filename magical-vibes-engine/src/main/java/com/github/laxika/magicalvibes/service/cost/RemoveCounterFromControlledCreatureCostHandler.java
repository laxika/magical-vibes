package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledCreatureCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.function.Predicate;

/**
 * Pays {@link RemoveCounterFromControlledCreatureCost}: remove counters of its kind from among creatures the payer
 * controls ("remove two +1/+1 counters from among creatures you control", Novijen Sages); a cost of any kind removes
 * -1/-1 and +1/+1 counters.
 */
@Component
public class RemoveCounterFromControlledCreatureCostHandler
        extends ChosenCountersCostHandler<RemoveCounterFromControlledCreatureCost> {

    public RemoveCounterFromControlledCreatureCostHandler(CounterPaymentSupport support,
                                                          @Lazy GameQueryService gameQueryService) {
        super(support, gameQueryService);
    }

    @Override
    public Class<RemoveCounterFromControlledCreatureCost> costType() {
        return RemoveCounterFromControlledCreatureCost.class;
    }

    @Override
    protected int counters(RemoveCounterFromControlledCreatureCost cost, int xValue) {
        return cost.count();
    }

    @Override
    protected Predicate<CounterType> allows(RemoveCounterFromControlledCreatureCost cost) {
        return cost.counterType() == CounterType.ANY
                ? kind -> kind == CounterType.PLUS_ONE_PLUS_ONE || kind == CounterType.MINUS_ONE_MINUS_ONE
                : kind -> kind == cost.counterType();
    }

    @Override
    protected boolean eligible(CostContext context, RemoveCounterFromControlledCreatureCost cost,
                               Permanent permanent) {
        return gameQueryService.isCreature(context.gameData(), permanent);
    }

    @Override
    public String cannotPayMessage(CostContext context, RemoveCounterFromControlledCreatureCost cost, int xValue) {
        return "No creature with enough " + counterNoun(cost) + "s to remove";
    }

    @Override
    protected CounterType namedKind(RemoveCounterFromControlledCreatureCost cost) {
        return cost.counterType() == CounterType.ANY ? null : cost.counterType();
    }
}
