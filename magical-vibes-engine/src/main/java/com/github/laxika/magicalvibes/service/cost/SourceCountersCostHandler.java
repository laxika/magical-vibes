package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * A cost that removes counters from one permanent the payer doesn't choose: the cost's source, or the permanent the
 * caller names ({@link CounterPaymentSupport#source}: the Aura or Equipment that granted the ability). The payer may
 * choose the kind of each counter ({@link CostObjects#counterKinds}); unchosen kinds are a -1/-1 counter, then a +1/+1
 * counter, then any other the cost allows. The counters come off together through {@link CounterPaymentSupport#remove},
 * and the payment's X is the number removed.
 *
 * @param <C> the cost record
 */
public abstract class SourceCountersCostHandler<C extends CostEffect> implements CostHandler<C> {

    protected final CounterPaymentSupport support;

    protected SourceCountersCostHandler(CounterPaymentSupport support) {
        this.support = support;
    }

    /** How many counters the cost removes from {@code source} with the X {@code xValue}. */
    protected abstract int counters(GameData gameData, C cost, int xValue, Permanent source);

    /** Which kinds of counter the cost may remove. */
    protected abstract Predicate<CounterType> allows(C cost);

    /** Whether the cost may remove no counter at all. */
    protected boolean allowsZero(C cost) {
        return false;
    }

    /** Whether the number of counters removed is the X. */
    protected boolean givesX(C cost) {
        return false;
    }

    /** Why the cost can't be paid when its permanent has left the battlefield. */
    protected String missingSourceMessage() {
        return "The source is no longer on the battlefield";
    }

    @Override
    public boolean canPay(CostContext context, C cost, int xValue) {
        Permanent source = support.source(context, CostObjects.NONE);
        if (source == null) {
            return false;
        }
        int counters = counters(context.gameData(), cost, xValue, source);
        return (counters > 0 || (counters == 0 && allowsZero(cost)))
                && support.removableCount(context.gameData(), source, allows(cost)) >= counters;
    }

    @Override
    public CostObjects candidates(CostContext context, C cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, C cost, int xValue) {
        return check(context, cost, xValue, ownObjects(context, cost));
    }

    @Override
    public Optional<GameText> check(CostContext context, C cost, int xValue, CostObjects objects) {
        Permanent source = support.source(context, objects);
        if (source == null) {
            return Optional.of(GameText.plain(missingSourceMessage()));
        }
        GameData gameData = context.gameData();
        int counters = counters(gameData, cost, xValue, source);
        int available = support.removableCount(gameData, source, allows(cost));
        if (counters < 0 || (counters == 0 && !allowsZero(cost))) {
            return Optional.of(GameText.plain("Must remove between one and " + available + " counters"));
        }
        if (available < counters) {
            return Optional.of(GameText.plain("Not enough counters to remove (need " + counters + ", have "
                    + available + ")"));
        }
        for (CounterType kind : objects.counterKinds()) {
            if (kind != null && !allows(cost).test(kind)) {
                return Optional.of(GameText.plain("This cost can't remove " + CounterPaymentSupport.label(kind)
                        + " counters"));
            }
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, C cost, int xValue, CostObjects objects) {
        GameData gameData = context.gameData();
        Permanent source = support.source(context, objects);
        if (source == null) {
            return givesX(cost) ? PaidCost.NOTHING.withXValue(0) : PaidCost.NOTHING;
        }
        int counters = counters(gameData, cost, xValue, source);
        List<CounterType> kinds = objects.counterKinds().size() == counters && !objects.counterKinds().contains(null)
                ? objects.counterKinds() : support.defaultKinds(gameData, source, allows(cost), counters, List.of());
        support.remove(context, List.of(new CounterPaymentSupport.Removal(source, kinds)));
        return new PaidCost(List.of(), List.of(source.getId()), givesX(cost) ? counters : null);
    }
}
