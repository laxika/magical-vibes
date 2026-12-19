package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.PutSelfOnBottomOfOwnersLibraryCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Pays {@link PutSelfOnBottomOfOwnersLibraryCost}: "Put this on the bottom of its owner's library", the source to the
 * bottom of its owner's library.
 */
@Component
public class PutSelfOnBottomOfOwnersLibraryCostHandler extends SourcePermanentMoveCostHandler<PutSelfOnBottomOfOwnersLibraryCost> {

    public PutSelfOnBottomOfOwnersLibraryCostHandler(PermanentMovePaymentSupport support, @Lazy GameQueryService gameQueryService) {
        super(support, gameQueryService, PermanentMovePaymentSupport.Destination.LIBRARY_BOTTOM);
    }

    @Override
    public Class<PutSelfOnBottomOfOwnersLibraryCost> costType() {
        return PutSelfOnBottomOfOwnersLibraryCost.class;
    }
}
