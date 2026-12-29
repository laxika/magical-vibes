package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.EachOpponentGainsLifeCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Pays "have each opponent gain N life"; a player who can't gain life can't be made to for it (CR 118.3). */
@Component
public class EachOpponentGainsLifeCostHandler implements CostHandler<EachOpponentGainsLifeCost> {

    private final GameQueryService gameQueryService;
    private final LifeSupport lifeSupport;

    public EachOpponentGainsLifeCostHandler(@Lazy GameQueryService gameQueryService, @Lazy LifeSupport lifeSupport) {
        this.gameQueryService = gameQueryService;
        this.lifeSupport = lifeSupport;
    }

    @Override
    public Class<EachOpponentGainsLifeCost> costType() {
        return EachOpponentGainsLifeCost.class;
    }

    private static List<UUID> opponents(CostContext context) {
        return context.gameData().orderedPlayerIds.stream().filter(id -> !id.equals(context.payerId())).toList();
    }

    @Override
    public boolean canPay(CostContext context, EachOpponentGainsLifeCost cost, int xValue) {
        return opponents(context).stream().allMatch(id -> gameQueryService.canPlayerGainLife(context.gameData(), id));
    }

    @Override
    public CostObjects candidates(CostContext context, EachOpponentGainsLifeCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> check(CostContext context, EachOpponentGainsLifeCost cost, int xValue,
                                    CostObjects objects) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain("An opponent can't gain life"));
    }

    @Override
    public PaidCost pay(CostContext context, EachOpponentGainsLifeCost cost, int xValue, CostObjects objects) {
        for (UUID opponent : opponents(context)) {
            lifeSupport.applyGainLife(context.gameData(), opponent, cost.amount(),
                    context.source() == null ? null : context.source().getName());
        }
        return PaidCost.NOTHING;
    }
}
