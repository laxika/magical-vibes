package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SaddleCost;
import com.github.laxika.magicalvibes.model.rules.CrewEvent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.EnumSet;

/**
 * Pays {@link SaddleCost}: saddle N, "tap any number of other untapped creatures you control with total power N or
 * greater" (CR 702.171a), each creature counting its power as the Mount's saddle rules read it and reported as
 * saddling it.
 */
@Component
public class SaddleCostHandler extends PowerBasedTapCostHandler<SaddleCost> {

    public SaddleCostHandler(PermanentTapPaymentSupport support, @Lazy GameQueryService gameQueryService) {
        super(support, gameQueryService);
    }

    @Override
    public Class<SaddleCost> costType() {
        return SaddleCost.class;
    }

    @Override
    protected int power(CostContext context, SaddleCost cost, Permanent creature) {
        return gameQueryService.getEffectivePowerForCrewOrSaddle(context.gameData(), sourcePermanent(context),
                creature, false);
    }

    @Override
    protected PermanentTapPaymentSupport.TapStep step(CostContext context, SaddleCost cost) {
        Permanent mount = sourcePermanent(context);
        GameData gameData = context.gameData();
        return new PermanentTapPaymentSupport.TapStep() {
            @Override
            public void afterBecameTapped(Permanent tapped) {
                gameData.rulesEvents.occur(new CrewEvent.CreatureTappedToCrewOrSaddle(tapped, mount,
                        context.payerId(), false, true, EnumSet.noneOf(CardSubtype.class)));
            }

            @Override
            public GameLog.Builder endLogLine(CostContext ignored, Permanent tapped, GameLog.Builder line) {
                return poweredLine(context, cost, tapped, line);
            }
        };
    }
}
