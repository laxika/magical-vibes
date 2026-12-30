package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.RemoveOneOrMoreCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Predicate;

/**
 * Pays {@link RemoveOneOrMoreCountersFromSourceCost}: remove X counters of its kind from the source, X announced with
 * the ability and at least one.
 */
@Component
public class RemoveOneOrMoreCountersFromSourceCostHandler
        extends SourceCountersCostHandler<RemoveOneOrMoreCountersFromSourceCost> {

    public RemoveOneOrMoreCountersFromSourceCostHandler(CounterPaymentSupport support) {
        super(support);
    }

    @Override
    public Class<RemoveOneOrMoreCountersFromSourceCost> costType() {
        return RemoveOneOrMoreCountersFromSourceCost.class;
    }

    @Override
    public Optional<GameText> check(CostContext context, RemoveOneOrMoreCountersFromSourceCost cost, int xValue,
                                    CostObjects objects) {
        Permanent source = support.source(context, objects);
        int available = source == null ? 0 : support.removableCount(context.gameData(), source, allows(cost));
        if (source != null && (xValue < 1 || xValue > available)) {
            return Optional.of(GameText.plain("Must remove between one and " + available + " counters"));
        }
        return super.check(context, cost, xValue, objects);
    }

    @Override
    protected int counters(GameData gameData, RemoveOneOrMoreCountersFromSourceCost cost, int xValue,
                           Permanent source) {
        return xValue;
    }

    @Override
    protected Predicate<CounterType> allows(RemoveOneOrMoreCountersFromSourceCost cost) {
        return kind -> kind == cost.counterType();
    }

    @Override
    protected boolean givesX(RemoveOneOrMoreCountersFromSourceCost cost) {
        return true;
    }
}
