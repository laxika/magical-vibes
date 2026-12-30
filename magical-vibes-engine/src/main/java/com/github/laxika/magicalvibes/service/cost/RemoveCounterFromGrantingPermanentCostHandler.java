package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromGrantingPermanentCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Predicate;

/**
 * Pays {@link RemoveCounterFromGrantingPermanentCost}: remove its counters from the Aura that granted the ability,
 * which the activation names, not from the permanent activating it.
 */
@Component
public class RemoveCounterFromGrantingPermanentCostHandler
        extends SourceCountersCostHandler<RemoveCounterFromGrantingPermanentCost> {

    public RemoveCounterFromGrantingPermanentCostHandler(CounterPaymentSupport support) {
        super(support);
    }

    @Override
    public Class<RemoveCounterFromGrantingPermanentCost> costType() {
        return RemoveCounterFromGrantingPermanentCost.class;
    }

    /** The granting permanent is named by the activation, so only {@link #check} judges it. */
    @Override
    public boolean canPay(CostContext context, RemoveCounterFromGrantingPermanentCost cost, int xValue) {
        return true;
    }

    @Override
    public CostObjects ownObjects(CostContext context, RemoveCounterFromGrantingPermanentCost cost) {
        return context.granter();
    }

    @Override
    public Optional<GameText> check(CostContext context, RemoveCounterFromGrantingPermanentCost cost, int xValue,
                                    CostObjects objects) {
        if (objects.permanentIds().isEmpty()) {
            return Optional.of(GameText.plain(missingSourceMessage()));
        }
        return super.check(context, cost, xValue, objects);
    }

    @Override
    protected String missingSourceMessage() {
        return "The granting permanent is not on the battlefield";
    }

    @Override
    protected int counters(GameData gameData, RemoveCounterFromGrantingPermanentCost cost, int xValue,
                           Permanent source) {
        return cost.count();
    }

    @Override
    protected Predicate<CounterType> allows(RemoveCounterFromGrantingPermanentCost cost) {
        return cost.counterType() == CounterType.ANY ? kind -> true : kind -> kind == cost.counterType();
    }
}
