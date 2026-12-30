package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Optional;
import java.util.Set;

/**
 * Pays {@link DelveCost}: any number of the payer's graveyard cards are exiled, each linked to the spell, whose own
 * "exiled with" ability may read them. How many the spell's generic mana leaves room for is its cast's to
 * say (CR 702.66a).
 */
@Component
public class DelveCostHandler implements CostHandler<DelveCost> {

    private final GraveyardCardPaymentSupport support;

    public DelveCostHandler(GraveyardCardPaymentSupport support) {
        this.support = support;
    }

    @Override
    public Class<DelveCost> costType() {
        return DelveCost.class;
    }

    @Override
    public boolean canPay(CostContext context, DelveCost cost, int xValue) {
        return true;
    }

    @Override
    public CostObjects candidates(CostContext context, DelveCost cost, int xValue) {
        return CostObjects.graveyardCards(support.graveyardCards(context, context.payerId(), null));
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, DelveCost cost, int xValue) {
        return Optional.of(CostQuestion.anyNumber(candidates(context, cost, xValue), "cards",
                "to exile from your graveyard for delve"));
    }

    @Override
    public Optional<GameText> check(CostContext context, DelveCost cost, int xValue, CostObjects objects) {
        Set<Card> cards = Collections.newSetFromMap(new IdentityHashMap<>());
        cards.addAll(objects.graveyardCards());
        if (cards.size() != objects.graveyardCards().size()) {
            return Optional.of(GameText.plain("Duplicate graveyard cards chosen for delve"
                    + ExileCardsFromGraveyardCostHandler.suffix(context)));
        }
        Set<Card> candidates = Collections.newSetFromMap(new IdentityHashMap<>());
        candidates.addAll(candidates(context, cost, xValue).graveyardCards());
        return candidates.containsAll(cards) ? Optional.empty()
                : Optional.of(GameText.plain("Only cards in your graveyard can be exiled for delve"
                + ExileCardsFromGraveyardCostHandler.suffix(context)));
    }

    @Override
    public PaidCost pay(CostContext context, DelveCost cost, int xValue, CostObjects objects) {
        return PaidCost.ofCards(support.exileLinkedToSpell(context, objects.graveyardCards(),
                line -> line.text(" for delve on ").card(context.source()).text(".")));
    }
}
