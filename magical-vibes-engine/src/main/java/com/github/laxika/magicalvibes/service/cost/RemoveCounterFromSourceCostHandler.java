package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import org.springframework.stereotype.Component;

import java.util.function.Predicate;

/**
 * Pays {@link RemoveCounterFromSourceCost}: remove its counters from the cost's source ("remove three charge counters
 * from this artifact"; a resolution's "remove two oil counters from it"); a cost of any kind removes the kinds its
 * payer chooses.
 */
@Component
public class RemoveCounterFromSourceCostHandler extends SourceCountersCostHandler<RemoveCounterFromSourceCost> {

    public RemoveCounterFromSourceCostHandler(CounterPaymentSupport support) {
        super(support);
    }

    @Override
    public Class<RemoveCounterFromSourceCost> costType() {
        return RemoveCounterFromSourceCost.class;
    }

    @Override
    protected int counters(GameData gameData, RemoveCounterFromSourceCost cost, int xValue, Permanent source) {
        return cost.count();
    }

    @Override
    protected Predicate<CounterType> allows(RemoveCounterFromSourceCost cost) {
        return cost.counterType() == CounterType.ANY ? kind -> true : kind -> kind == cost.counterType();
    }
}
