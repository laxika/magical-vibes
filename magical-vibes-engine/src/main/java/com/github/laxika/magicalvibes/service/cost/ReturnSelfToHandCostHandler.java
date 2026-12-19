package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.ReturnSelfToHandCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Pays {@link ReturnSelfToHandCost}: "Return this enchantment to its owner's hand" (Cycle of Life), the source to its
 * owner's hand.
 */
@Component
public class ReturnSelfToHandCostHandler extends SourcePermanentMoveCostHandler<ReturnSelfToHandCost> {

    public ReturnSelfToHandCostHandler(PermanentMovePaymentSupport support, @Lazy GameQueryService gameQueryService) {
        super(support, gameQueryService, PermanentMovePaymentSupport.Destination.HAND);
    }

    @Override
    public Class<ReturnSelfToHandCost> costType() {
        return ReturnSelfToHandCost.class;
    }
}
