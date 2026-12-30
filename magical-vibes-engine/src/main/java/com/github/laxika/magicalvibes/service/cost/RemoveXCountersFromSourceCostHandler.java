package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.RemoveXCountersFromSourceCost;
import org.springframework.stereotype.Component;

import java.util.function.Predicate;

/**
 * Pays {@link RemoveXCountersFromSourceCost}: remove X counters of its kind from the source, X announced with the
 * ability (Night Dealings), or all of them (Jar of Eyeballs; Hankyu's from the Equipment the activation names), none
 * being a legal payment. The payment's X is the number removed.
 */
@Component
public class RemoveXCountersFromSourceCostHandler extends SourceCountersCostHandler<RemoveXCountersFromSourceCost> {

    public RemoveXCountersFromSourceCostHandler(CounterPaymentSupport support) {
        super(support);
    }

    @Override
    public Class<RemoveXCountersFromSourceCost> costType() {
        return RemoveXCountersFromSourceCost.class;
    }

    @Override
    protected int counters(GameData gameData, RemoveXCountersFromSourceCost cost, int xValue, Permanent source) {
        return cost.all() ? support.removableCount(gameData, source, allows(cost)) : xValue;
    }

    @Override
    protected Predicate<CounterType> allows(RemoveXCountersFromSourceCost cost) {
        return kind -> kind == cost.counterType();
    }

    @Override
    protected boolean allowsZero(RemoveXCountersFromSourceCost cost) {
        return true;
    }

    @Override
    protected boolean givesX(RemoveXCountersFromSourceCost cost) {
        return true;
    }

    @Override
    public CostObjects ownObjects(CostContext context, RemoveXCountersFromSourceCost cost) {
        return cost.fromGrantingEquipment() ? context.granter() : CostObjects.NONE;
    }
}
