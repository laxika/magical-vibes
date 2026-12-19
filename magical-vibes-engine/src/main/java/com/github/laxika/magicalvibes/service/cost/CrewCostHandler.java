package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.EnchantedCreatureCantCrewEffect;
import com.github.laxika.magicalvibes.model.rules.CrewEvent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;

/**
 * Pays {@link CrewCost}: crew N, "tap any number of other untapped creatures you control with total power N or
 * greater" (CR 702.122a), or the same tap cost that crews nothing. A creature that crews counts its power as the
 * Vehicle's crew rules read it, one that "can't crew Vehicles" can't be tapped for it, and each crewing creature is
 * recorded on the Vehicle with the creature types it had as it was tapped (a changeling every one, CR 702.73a).
 */
@Component
public class CrewCostHandler extends PowerBasedTapCostHandler<CrewCost> {

    public CrewCostHandler(PermanentTapPaymentSupport support, @Lazy GameQueryService gameQueryService) {
        super(support, gameQueryService);
    }

    @Override
    public Class<CrewCost> costType() {
        return CrewCost.class;
    }

    @Override
    protected int power(CostContext context, CrewCost cost, Permanent creature) {
        return gameQueryService.getEffectivePowerForCrewOrSaddle(context.gameData(), sourcePermanent(context),
                creature, cost.crewsVehicle());
    }

    @Override
    protected boolean mayTap(CostContext context, CrewCost cost, Permanent creature) {
        return !cost.crewsVehicle() || !gameQueryService.hasAuraWithEffect(context.gameData(), creature,
                EnchantedCreatureCantCrewEffect.class);
    }

    @Override
    protected PermanentTapPaymentSupport.TapStep step(CostContext context, CrewCost cost) {
        Permanent vehicle = sourcePermanent(context);
        GameData gameData = context.gameData();
        return new PermanentTapPaymentSupport.TapStep() {
            @Override
            public void beforeBecameTapped(Permanent tapped) {
                if (cost.crewsVehicle() && vehicle != null) {
                    vehicle.recordCreatureThatCrewedThisTurn(tapped.getId());
                }
            }

            @Override
            public void afterBecameTapped(Permanent tapped) {
                gameData.rulesEvents.occur(new CrewEvent.CreatureTappedToCrewOrSaddle(tapped, vehicle,
                        context.payerId(), cost.crewsVehicle(), false,
                        cost.crewsVehicle() ? creatureTypes(gameData, tapped) : Set.of()));
            }

            @Override
            public GameLog.Builder endLogLine(CostContext ignored, Permanent tapped, GameLog.Builder line) {
                return poweredLine(context, cost, tapped, line);
            }
        };
    }

    private Set<CardSubtype> creatureTypes(GameData gameData, Permanent creature) {
        Set<CardSubtype> types = EnumSet.noneOf(CardSubtype.class);
        gameQueryService.effectiveCreatureSubtypes(gameData, creature).stream()
                .filter(gameQueryService::isCreatureSubtype)
                .forEach(types::add);
        if (gameQueryService.hasKeyword(gameData, creature, Keyword.CHANGELING)) {
            for (CardSubtype subtype : CardSubtype.values()) {
                if (gameQueryService.isCreatureSubtype(subtype)) {
                    types.add(subtype);
                }
            }
        }
        return types;
    }
}
