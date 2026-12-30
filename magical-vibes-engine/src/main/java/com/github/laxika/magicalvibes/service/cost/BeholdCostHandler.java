package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link BeholdCost}: the permanents named are chosen and the hand cards named are revealed (CR 701.4a); none of
 * them moves. A behold of a creature type chosen takes creatures only, of the type the cost was resolved to
 * ({@link BeholdCost#ofType}).
 */
@Component
public class BeholdCostHandler extends PermanentOrHandCardCostHandler<BeholdCost> {

    private final CardRevealService cardRevealService;
    private final GameLogService gameLogService;

    public BeholdCostHandler(PermanentMovePaymentSupport permanents, HandCardPaymentSupport hand,
                             @Lazy CardRevealService cardRevealService, @Lazy GameLogService gameLogService) {
        super(permanents, hand);
        this.cardRevealService = cardRevealService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<BeholdCost> costType() {
        return BeholdCost.class;
    }

    @Override
    protected PermanentPredicate permanentFilter(BeholdCost cost) {
        PermanentPredicate ofType = new PermanentHasSubtypePredicate(cost.subtype());
        return cost.chosenCreatureType()
                ? new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(), ofType)) : ofType;
    }

    @Override
    protected CardPredicate cardFilter(BeholdCost cost) {
        CardPredicate ofType = new CardSubtypePredicate(cost.subtype());
        return cost.chosenCreatureType()
                ? new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.CREATURE), ofType)) : ofType;
    }

    @Override
    protected int count(BeholdCost cost) {
        return cost.count();
    }

    /**
     * An optional one may name nothing, unless its payer chose a creature type for it: declining was choosing none. The
     * mana one may cost instead is its caller's to judge.
     */
    @Override
    protected boolean mayDecline(BeholdCost cost) {
        return cost.optional() && (!cost.chosenCreatureType() || cost.subtype() == null);
    }

    /** Nothing while the creature type isn't chosen. */
    @Override
    public CostObjects candidates(CostContext context, BeholdCost cost, int xValue) {
        return cost.subtype() == null ? CostObjects.NONE : super.candidates(context, cost, xValue);
    }

    @Override
    protected String demand(BeholdCost cost) {
        return "behold " + cost.phrase();
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, BeholdCost cost, int xValue) {
        String orPay = cost.alternativeManaCost() == null ? "" : ", or pay " + cost.alternativeManaCost() + ",";
        return Optional.of(CostQuestion.between(mayDecline(cost) ? 0 : cost.count(), cost.count(),
                candidates(context, cost, xValue), cost.phrase(), "to behold" + orPay));
    }

    @Override
    public PaidCost pay(CostContext context, BeholdCost cost, int xValue, CostObjects objects) {
        RevealCardFromHandCostHandler.reveal(context, objects.handCards(), cardRevealService, gameLogService);
        return new PaidCost(objects.handCards(), objects.permanentIds(), null);
    }
}
