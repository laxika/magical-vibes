package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.RevealSourceChosenSubtypeCost;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Pays {@link RevealSourceChosenSubtypeCost}: the creature type its source secretly chose is revealed (logged for
 * every player), when it chose one.
 */
@Component
public class RevealSourceChosenSubtypeCostHandler implements CostHandler<RevealSourceChosenSubtypeCost> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    public RevealSourceChosenSubtypeCostHandler(@Lazy GameQueryService gameQueryService,
                                                @Lazy GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<RevealSourceChosenSubtypeCost> costType() {
        return RevealSourceChosenSubtypeCost.class;
    }

    @Override
    public boolean canPay(CostContext context, RevealSourceChosenSubtypeCost cost, int xValue) {
        return true;
    }

    @Override
    public CostObjects candidates(CostContext context, RevealSourceChosenSubtypeCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public void validate(CostContext context, RevealSourceChosenSubtypeCost cost, int xValue, CostObjects objects) {
    }

    @Override
    public PaidCost pay(CostContext context, RevealSourceChosenSubtypeCost cost, int xValue, CostObjects objects) {
        Permanent source = context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
        if (source != null && source.getChosenSubtype() != null) {
            gameLogService.append(context.gameData(), GameLog.cardThen(source.getCard(),
                    " reveals the chosen creature type: " + source.getChosenSubtype().getDisplayName() + "."));
        }
        return PaidCost.NOTHING;
    }
}
