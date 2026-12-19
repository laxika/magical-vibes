package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.DiscardLastDrawnCardCost;
import org.springframework.stereotype.Component;

/** Pays {@link DiscardLastDrawnCardCost}: discard the card drawn last this turn. */
@Component
public class DiscardLastDrawnCardCostHandler extends HandCardCostHandler<DiscardLastDrawnCardCost> {

    public DiscardLastDrawnCardCostHandler(HandCardPaymentSupport support) {
        super(support);
    }

    @Override
    public Class<DiscardLastDrawnCardCost> costType() {
        return DiscardLastDrawnCardCost.class;
    }
}
