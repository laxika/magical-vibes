package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnSourceCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link PutCounterOnSourceCost}: put the counters on the cost's source permanent (Devoted Druid's "put a -1/-1
 * counter on this creature", cumulative upkeep's age-type counter). A source that has left the battlefield or can't
 * get the counters can't pay it (CR 118.3). The payment's permanent is the source.
 */
@Component
public class PutCounterOnSourceCostHandler implements CostHandler<PutCounterOnSourceCost> {

    private final CounterPaymentSupport support;
    private final GameQueryService gameQueryService;

    public PutCounterOnSourceCostHandler(CounterPaymentSupport support, @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<PutCounterOnSourceCost> costType() {
        return PutCounterOnSourceCost.class;
    }

    @Override
    public boolean canPay(CostContext context, PutCounterOnSourceCost cost, int xValue) {
        Permanent source = support.source(context, CostObjects.NONE);
        return source != null && support.canGet(context.gameData(), source, cost.counterType());
    }

    @Override
    public CostObjects candidates(CostContext context, PutCounterOnSourceCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> check(CostContext context, PutCounterOnSourceCost cost, int xValue, CostObjects objects) {
        Permanent source = support.source(context, objects);
        if (source == null) {
            return Optional.of(GameText.plain("The source is no longer on the battlefield"));
        }
        if (gameQueryService.counterReplacements().cantHaveCounters(context.gameData(), source)) {
            return Optional.of(GameText.plain("Counters can't be put on this permanent"));
        }
        if (!support.canGet(context.gameData(), source, cost.counterType())) {
            return Optional.of(GameText.plain("Required counters can't be put on this permanent"));
        }
        return Optional.empty();
    }

    @Override
    public List<ChoiceContext.PlannedCounters> countersPut(CostContext context, PutCounterOnSourceCost cost, int xValue,
                                                           CostObjects objects) {
        return support.placement(context, support.source(context, objects), cost.counterType(), cost.count());
    }

    @Override
    public PaidCost pay(CostContext context, PutCounterOnSourceCost cost, int xValue, CostObjects objects) {
        Permanent source = support.source(context, objects);
        support.put(context, countersPut(context, cost, xValue, objects));
        return new PaidCost(List.of(), source == null ? List.of() : List.of(source.getId()), null);
    }
}
