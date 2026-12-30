package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.RemoveOneOrMoreCountersFromControlledPermanentsCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * Pays {@link RemoveOneOrMoreCountersFromControlledPermanentsCost}: remove X counters, X announced with the ability,
 * from among the matching permanents the payer controls (Jetfire), or all X from the one chosen (Moxite Refinery,
 * which may remove none); the payer chooses the kind of each counter of a cost of any kind.
 */
@Component
public class RemoveOneOrMoreCountersFromControlledPermanentsCostHandler
        extends ChosenCountersCostHandler<RemoveOneOrMoreCountersFromControlledPermanentsCost> {

    private final PredicateEvaluationService predicateEvaluationService;

    public RemoveOneOrMoreCountersFromControlledPermanentsCostHandler(
            CounterPaymentSupport support, @Lazy GameQueryService gameQueryService,
            @Lazy PredicateEvaluationService predicateEvaluationService) {
        super(support, gameQueryService);
        this.predicateEvaluationService = predicateEvaluationService;
    }

    @Override
    public Class<RemoveOneOrMoreCountersFromControlledPermanentsCost> costType() {
        return RemoveOneOrMoreCountersFromControlledPermanentsCost.class;
    }

    @Override
    protected int counters(RemoveOneOrMoreCountersFromControlledPermanentsCost cost, int xValue) {
        return xValue;
    }

    @Override
    protected Predicate<CounterType> allows(RemoveOneOrMoreCountersFromControlledPermanentsCost cost) {
        return cost.counterType() == CounterType.ANY ? kind -> true : kind -> kind == cost.counterType();
    }

    @Override
    protected boolean eligible(CostContext context, RemoveOneOrMoreCountersFromControlledPermanentsCost cost,
                               Permanent permanent) {
        return cost.permanentPredicate() == null || predicateEvaluationService.matchesPermanentPredicate(
                context.gameData(), permanent, cost.permanentPredicate());
    }

    @Override
    protected boolean fromOnePermanent(RemoveOneOrMoreCountersFromControlledPermanentsCost cost) {
        return cost.fromOnePermanent();
    }

    @Override
    protected boolean allowsZero(RemoveOneOrMoreCountersFromControlledPermanentsCost cost) {
        return cost.allowsZero();
    }

    @Override
    protected CounterType namedKind(RemoveOneOrMoreCountersFromControlledPermanentsCost cost) {
        return cost.counterType() == CounterType.ANY ? null : cost.counterType();
    }

    /** An X as large as the counters that could be removed. */
    @Override
    public Optional<XBounds> xBounds(CostContext context, RemoveOneOrMoreCountersFromControlledPermanentsCost cost,
                                     CostObjects free) {
        Map<UUID, Integer> left = countersLeft(context, cost, List.of());
        left.keySet().retainAll(free.permanentIds());
        IntStream counters = left.values().stream().mapToInt(Integer::intValue);
        return Optional.of(new XBounds(cost.allowsZero() ? 0 : 1,
                cost.fromOnePermanent() ? counters.max().orElse(0) : counters.sum()));
    }
}
