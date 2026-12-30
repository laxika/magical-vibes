package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Predicate;

/**
 * Pays {@link TapCreaturesForManaCost}: tap any number of the payer's untapped creatures, each paying for one generic
 * mana of the spell or ability, as one batch of taps. How many may be tapped (no more than the generic mana) and
 * whether the ability's own source may be is its caller's to judge; the number tapped is the X the payment gives.
 */
@Component
public class TapCreaturesForManaCostHandler implements CostHandler<TapCreaturesForManaCost> {

    private static final PermanentTapPaymentSupport.TapStep REDUCES_COST = new PermanentTapPaymentSupport.TapStep() {
        @Override
        public GameLog.Builder endLogLine(CostContext context, Permanent tapped, GameLog.Builder line) {
            return context.purpose() == CostPurpose.SPELL_CAST
                    ? line.text(" to reduce the cost of ").card(context.source()).text(".")
                    : context.endLogLine(line);
        }
    };

    private final PermanentTapPaymentSupport support;
    private final GameQueryService gameQueryService;

    public TapCreaturesForManaCostHandler(PermanentTapPaymentSupport support,
                                          @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<TapCreaturesForManaCost> costType() {
        return TapCreaturesForManaCost.class;
    }

    private Predicate<Permanent> creature(CostContext context) {
        return permanent -> gameQueryService.isCreature(context.gameData(), permanent);
    }

    @Override
    public boolean canPay(CostContext context, TapCreaturesForManaCost cost, int xValue) {
        return true;
    }

    @Override
    public CostObjects candidates(CostContext context, TapCreaturesForManaCost cost, int xValue) {
        return CostObjects.permanents(support.candidateIds(context, creature(context), false));
    }

    @Override
    public CostQuestion question(CostContext context, TapCreaturesForManaCost cost, int xValue) {
        return CostQuestion.anyNumber(candidates(context, cost, xValue), "untapped creatures",
                "to tap, each paying for {1},");
    }

    @Override
    public Optional<GameText> check(CostContext context, TapCreaturesForManaCost cost, int xValue, CostObjects objects) {
        return support.check(context, objects.permanentIds(), creature(context), false,
                "You may select only creatures you control");
    }

    @Override
    public PaidCost pay(CostContext context, TapCreaturesForManaCost cost, int xValue, CostObjects objects) {
        PaidCost paid = support.tap(context, support.permanents(context.gameData(), objects.permanentIds()),
                REDUCES_COST);
        return paid.withXValue(paid.permanentIds().size());
    }
}
