package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Predicate;

/**
 * Pays {@link TapAnyNumberOfPermanentsCost}: tap any number of the payer's untapped permanents matching its filter
 * (Burn at the Stake), none included, as one batch of taps. The number tapped is the X the payment gives.
 */
@Component
public class TapAnyNumberOfPermanentsCostHandler implements CostHandler<TapAnyNumberOfPermanentsCost> {

    private final PermanentTapPaymentSupport support;

    public TapAnyNumberOfPermanentsCostHandler(PermanentTapPaymentSupport support) {
        this.support = support;
    }

    @Override
    public Class<TapAnyNumberOfPermanentsCost> costType() {
        return TapAnyNumberOfPermanentsCost.class;
    }

    private Predicate<Permanent> fits(CostContext context, TapAnyNumberOfPermanentsCost cost) {
        return permanent -> support.matches(context.gameData(), permanent, cost.filter());
    }

    @Override
    public boolean canPay(CostContext context, TapAnyNumberOfPermanentsCost cost, int xValue) {
        return true;
    }

    @Override
    public CostObjects candidates(CostContext context, TapAnyNumberOfPermanentsCost cost, int xValue) {
        return CostObjects.permanents(support.candidateIds(context, fits(context, cost), false));
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, TapAnyNumberOfPermanentsCost cost, int xValue) {
        return Optional.of(CostQuestion.anyNumber(candidates(context, cost, xValue), "untapped permanents", "to tap"));
    }

    @Override
    public Optional<GameText> check(CostContext context, TapAnyNumberOfPermanentsCost cost, int xValue,
                                    CostObjects objects) {
        return support.check(context, objects.permanentIds(), fits(context, cost), false,
                "Permanent does not match the tap cost" + (context.source() == null ? ""
                        : " of " + context.source().getName()));
    }

    @Override
    public PaidCost pay(CostContext context, TapAnyNumberOfPermanentsCost cost, int xValue, CostObjects objects) {
        PaidCost paid = support.tap(context, support.permanents(context.gameData(), objects.permanentIds()),
                PermanentTapPaymentSupport.TapStep.PLAIN);
        return paid.withXValue(paid.permanentIds().size());
    }
}
