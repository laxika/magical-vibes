package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Pays {@link ReturnPermanentToHandCost}: return the cost's number of matching permanents the payer controls (any
 * player's for an {@code anyController} ransom) to their owners' hands, or any number of them for an {@code anyNumber}
 * spell cost, whose X is the number returned ("return X Swamps you control", Infernal Harvest). The permanents of one
 * payment leave together ({@link PermanentMovePaymentSupport#move}).
 */
@Component
public class ReturnPermanentToHandCostHandler implements ChosenPermanentsCostHandler<ReturnPermanentToHandCost> {

    private final PermanentMovePaymentSupport support;

    public ReturnPermanentToHandCostHandler(PermanentMovePaymentSupport support) {
        this.support = support;
    }

    @Override
    public Class<ReturnPermanentToHandCost> costType() {
        return ReturnPermanentToHandCost.class;
    }

    @Override
    public PermanentUse permanentUse() {
        return PermanentUse.MOVES;
    }

    @Override
    public boolean oneByOne(ReturnPermanentToHandCost cost) {
        return !cost.anyNumber();
    }

    @Override
    public boolean anyController(ReturnPermanentToHandCost cost) {
        return cost.anyController();
    }

    @Override
    public int count(CostContext context, ReturnPermanentToHandCost cost, int xValue) {
        return cost.count();
    }

    private Predicate<Permanent> fits(CostContext context, ReturnPermanentToHandCost cost) {
        return support.choosable(context, cost.filter(), false);
    }

    /** Any number, none included, can always be returned; otherwise the cost's number must be there to choose. */
    @Override
    public boolean canPay(CostContext context, ReturnPermanentToHandCost cost, int xValue) {
        return cost.anyNumber()
                || candidates(context, cost, xValue).permanentIds().size() >= count(context, cost, xValue);
    }

    @Override
    public CostObjects candidates(CostContext context, ReturnPermanentToHandCost cost, int xValue) {
        return CostObjects.permanents(support.candidateIds(context, cost.filter(), false, cost.anyController()));
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, ReturnPermanentToHandCost cost, int xValue) {
        CostObjects candidates = candidates(context, cost, xValue);
        return Optional.of(cost.anyNumber()
                ? CostQuestion.anyNumber(candidates, cost.description() == null ? "permanents you control"
                : cost.description(), "to return to their owner's hand")
                : CostQuestion.exactly(cost.count(), candidates, cost.phrase(),
                cost.count() == 1 ? "to return to its owner's hand" : "to return to their owner's hand"));
    }

    @Override
    public Optional<GameText> check(CostContext context, ReturnPermanentToHandCost cost, int xValue, CostObjects objects) {
        List<UUID> ids = objects.permanentIds();
        if (!cost.anyNumber() && ids.size() != count(context, cost, xValue)) {
            return Optional.of(GameText.plain(ids.isEmpty()
                    ? "Must return a permanent you control" + PermanentTapPaymentSupport.forWhat(context)
                    : "Must return exactly " + cost.count() + " permanents" + PermanentTapPaymentSupport.forWhat(context)));
        }
        return support.check(context, ids, cost.anyController(), fits(context, cost),
                "Return target does not match the return cost" + ofWhat(context));
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, ReturnPermanentToHandCost cost, int xValue,
                                        List<UUID> chosenSoFar,
                                        Permanent chosen) {
        if (chosenSoFar.contains(chosen.getId())) {
            return Optional.of(GameText.plain("Permanent was already chosen for this cost"));
        }
        return support.checkOne(context, chosen.getId(), cost.anyController(), fits(context, cost),
                "Must return a matching permanent");
    }

    /** Returns the permanents together; an any-number cost gives the number returned as the X. */
    @Override
    public PaidCost pay(CostContext context, ReturnPermanentToHandCost cost, int xValue, CostObjects objects) {
        PaidCost paid = support.move(context, support.permanents(context.gameData(), objects.permanentIds()),
                PermanentMovePaymentSupport.MoveTo.HAND, null);
        return cost.anyNumber() ? paid.withXValue(paid.permanentIds().size()) : paid;
    }

    @Override
    public String cannotPayMessage(CostContext context, ReturnPermanentToHandCost cost, int xValue) {
        return "Not enough permanents to return to hand (need " + count(context, cost, xValue) + ", have "
                + candidates(context, cost, xValue).permanentIds().size() + ")";
    }

    @Override
    public String prompt(ReturnPermanentToHandCost cost, List<UUID> chosenSoFar, int remaining) {
        if (cost.multiple() || cost.description() == null) {
            return "Choose a permanent to return to its owner's hand (" + remaining + " remaining).";
        }
        return "Choose a permanent to return to its owner's hand (" + cost.description() + ").";
    }

    private static String ofWhat(CostContext context) {
        return context.purpose() == CostPurpose.SPELL_CAST && context.source() != null
                ? " of " + context.source().getName() : "";
    }
}
