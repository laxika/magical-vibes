package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.function.Predicate;

/**
 * Pays {@link RemoveCounterFromControlledPermanentCost}: remove counters of the allowed kinds from among the matching
 * permanents the payer controls ("remove a counter from a permanent you control", Chisei, Heart of Oceans; "remove
 * three counters from among creatures you control", Tayam), not from the source when the cost says so; the payer
 * chooses the kind of each counter from a permanent with several.
 */
@Component
public class RemoveCounterFromControlledPermanentCostHandler
        extends ChosenCountersCostHandler<RemoveCounterFromControlledPermanentCost> {

    private final PredicateEvaluationService predicateEvaluationService;

    public RemoveCounterFromControlledPermanentCostHandler(CounterPaymentSupport support,
                                                           @Lazy GameQueryService gameQueryService,
                                                           @Lazy PredicateEvaluationService predicateEvaluationService) {
        super(support, gameQueryService);
        this.predicateEvaluationService = predicateEvaluationService;
    }

    @Override
    public Class<RemoveCounterFromControlledPermanentCost> costType() {
        return RemoveCounterFromControlledPermanentCost.class;
    }

    @Override
    protected int counters(RemoveCounterFromControlledPermanentCost cost, int xValue) {
        return cost.count();
    }

    @Override
    protected Predicate<CounterType> allows(RemoveCounterFromControlledPermanentCost cost) {
        return cost::allows;
    }

    @Override
    protected boolean eligible(CostContext context, RemoveCounterFromControlledPermanentCost cost,
                               Permanent permanent) {
        UUID sourceId = context.sourcePermanentId() != null ? context.sourcePermanentId()
                : context.entry() == null ? null : context.entry().getSourcePermanentId();
        return !(cost.excludeSource() && permanent.getId().equals(sourceId))
                && (cost.permanentFilter() == null || predicateEvaluationService.matchesPermanentPredicate(
                context.gameData(), permanent, cost.permanentFilter()));
    }

    @Override
    protected CounterType namedKind(RemoveCounterFromControlledPermanentCost cost) {
        return cost.allowedCounterTypes().size() == 1 && cost.allowedCounterTypes().getFirst() != CounterType.ANY
                ? cost.allowedCounterTypes().getFirst() : null;
    }
}
