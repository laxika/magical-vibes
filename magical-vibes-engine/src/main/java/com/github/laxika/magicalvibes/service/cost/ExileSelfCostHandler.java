package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Pays {@link ExileSelfCost}: "Exile this artifact", the source exiled, linked to itself when the cost tracks it (the
 * ability's "the exiled card" finds it).
 */
@Component
public class ExileSelfCostHandler extends SourcePermanentMoveCostHandler<ExileSelfCost> {

    public ExileSelfCostHandler(PermanentMovePaymentSupport support, @Lazy GameQueryService gameQueryService) {
        super(support, gameQueryService, PermanentMovePaymentSupport.Destination.EXILE);
    }

    @Override
    public Class<ExileSelfCost> costType() {
        return ExileSelfCost.class;
    }

    @Override
    protected UUID exiledWithId(CostContext context, ExileSelfCost cost) {
        return cost.trackWithSource() ? context.sourcePermanentId() : null;
    }
}
