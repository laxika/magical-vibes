package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pays a cost paid with permanents its payer controls, cards of their hand, or some of each, all of one quality:
 * a behold (CR 701.4a) and "choose a creature you control or reveal a creature card from your hand". Which quality and
 * how many the cost says; what paying does to them is its own handler's.
 *
 * @param <C> the cost record this handler pays
 */
abstract class PermanentOrHandCardCostHandler<C extends CostEffect> implements CostHandler<C> {

    protected final PermanentMovePaymentSupport permanents;
    protected final HandCardPaymentSupport hand;

    protected PermanentOrHandCardCostHandler(PermanentMovePaymentSupport permanents, HandCardPaymentSupport hand) {
        this.permanents = permanents;
        this.hand = hand;
    }

    /** The quality of the permanents that pay {@code cost}. */
    protected abstract PermanentPredicate permanentFilter(C cost);

    /** The quality of the hand cards that pay {@code cost}. */
    protected abstract CardPredicate cardFilter(C cost);

    /** How many objects {@code cost} takes. */
    protected int count(C cost) {
        return 1;
    }

    /** Whether {@code cost} is paid by naming nothing too. */
    protected boolean mayDecline(C cost) {
        return false;
    }

    /** What {@code cost} asks its payer to do: "behold a Goblin you control or a Goblin card in your hand". */
    protected abstract String demand(C cost);

    @Override
    public boolean canPay(CostContext context, C cost, int xValue) {
        return mayDecline(cost) || candidates(context, cost, xValue).size() >= count(cost);
    }

    @Override
    public CostObjects candidates(CostContext context, C cost, int xValue) {
        return new CostObjects(permanents.candidateIds(context, permanentFilter(cost), false, false),
                hand.handCards(context, cardFilter(cost)), List.of());
    }

    @Override
    public Optional<GameText> check(CostContext context, C cost, int xValue, CostObjects objects) {
        if (objects.isEmpty() && mayDecline(cost)) {
            return Optional.empty();
        }
        String must = "Must " + demand(cost) + PermanentTapPaymentSupport.forWhat(context);
        Set<Card> cards = Collections.newSetFromMap(new IdentityHashMap<>());
        cards.addAll(objects.handCards());
        if (objects.size() != count(cost) || cards.size() != objects.handCards().size()) {
            return Optional.of(GameText.plain(must));
        }
        Set<Card> candidates = Collections.newSetFromMap(new IdentityHashMap<>());
        candidates.addAll(hand.handCards(context, cardFilter(cost)));
        if (!candidates.containsAll(cards)) {
            return Optional.of(GameText.plain(must));
        }
        return permanents.check(context, objects.permanentIds(), false,
                permanents.choosable(context, permanentFilter(cost), false), must);
    }
}
