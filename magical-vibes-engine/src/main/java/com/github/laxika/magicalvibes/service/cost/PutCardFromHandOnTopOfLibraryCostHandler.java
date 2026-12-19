package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.PutCardFromHandOnTopOfLibraryCost;
import org.springframework.stereotype.Component;

/** Pays {@link PutCardFromHandOnTopOfLibraryCost}: put a card from hand on top of the library. */
@Component
public class PutCardFromHandOnTopOfLibraryCostHandler extends HandCardCostHandler<PutCardFromHandOnTopOfLibraryCost> {

    public PutCardFromHandOnTopOfLibraryCostHandler(HandCardPaymentSupport support) {
        super(support);
    }

    @Override
    public Class<PutCardFromHandOnTopOfLibraryCost> costType() {
        return PutCardFromHandOnTopOfLibraryCost.class;
    }
}
