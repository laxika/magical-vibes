package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.effect.LandDropCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Pays {@link LandDropCost} ("pay {D}"): the payer uses up one of the lands they could still play this turn. Only the
 * active player has land drops, as many as they may play this turn (CR 305.2); with none left the cost can't be paid.
 */
@Component
public class LandDropCostHandler implements CostHandler<LandDropCost> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    public LandDropCostHandler(@Lazy GameQueryService gameQueryService, @Lazy GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<LandDropCost> costType() {
        return LandDropCost.class;
    }

    @Override
    public boolean canPay(CostContext context, LandDropCost cost, int xValue) {
        GameData gameData = context.gameData();
        return context.payerId().equals(gameData.activePlayerId)
                && gameData.landDropsUsedThisTurn(context.payerId())
                < gameQueryService.getMaxLandsThisTurn(gameData, context.payerId());
    }

    @Override
    public CostObjects candidates(CostContext context, LandDropCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> check(CostContext context, LandDropCost cost, int xValue, CostObjects objects) {
        if (!canPay(context, cost, xValue)) {
            return Optional.of(GameText.plain(context.purpose() == CostPurpose.SPELL_CAST && context.source() != null
                    ? "No land drop available to cast " + context.source().getName()
                    : "No land drop available"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, LandDropCost cost, int xValue, CostObjects objects) {
        context.gameData().payLandDrop(context.payerId());
        if (gameLogService != null) {
            gameLogService.append(context.gameData(), context.endLogLine(GameLog.builder()
                    .text(context.payer().getUsername() + " pays a land drop")).build());
        }
        return PaidCost.NOTHING;
    }
}
