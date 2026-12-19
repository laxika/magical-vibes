package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import org.springframework.stereotype.Component;

/** Pays {@link DiscardCardTypeCost}: discard cards matching its predicate ("Discard a land card"). */
@Component
public class DiscardCardTypeCostHandler extends HandCardCostHandler<DiscardCardTypeCost> {

    public DiscardCardTypeCostHandler(HandCardPaymentSupport support) {
        super(support);
    }

    @Override
    public Class<DiscardCardTypeCost> costType() {
        return DiscardCardTypeCost.class;
    }
}
