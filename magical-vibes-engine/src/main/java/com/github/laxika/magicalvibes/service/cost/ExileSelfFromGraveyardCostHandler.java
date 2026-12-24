package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link ExileSelfFromGraveyardCost}: the card whose ability is activated from its owner's graveyard exiles itself
 * (embalm, eternalize, "Exile this card from your graveyard"), so the same card can't be activated again.
 */
@Component
public class ExileSelfFromGraveyardCostHandler implements CostHandler<ExileSelfFromGraveyardCost> {

    private final GraveyardCardPaymentSupport support;

    public ExileSelfFromGraveyardCostHandler(GraveyardCardPaymentSupport support) {
        this.support = support;
    }

    @Override
    public Class<ExileSelfFromGraveyardCost> costType() {
        return ExileSelfFromGraveyardCost.class;
    }

    @Override
    public boolean canPay(CostContext context, ExileSelfFromGraveyardCost cost, int xValue) {
        return !candidates(context, cost, xValue).graveyardCards().isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, ExileSelfFromGraveyardCost cost, int xValue) {
        Card source = context.source();
        return source != null && GraveyardCardPaymentSupport.graveyardOwnerOf(context.gameData(), source) != null
                ? CostObjects.graveyardCards(List.of(source)) : CostObjects.NONE;
    }

    @Override
    public Optional<GameText> check(CostContext context, ExileSelfFromGraveyardCost cost, int xValue, CostObjects objects) {
        if (!canPay(context, cost, xValue)) {
            return Optional.of(GameText.plain("The card is no longer in a graveyard to exile"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, ExileSelfFromGraveyardCost cost, int xValue, CostObjects objects) {
        return PaidCost.ofCards(support.exile(context, List.of(context.source())));
    }
}
