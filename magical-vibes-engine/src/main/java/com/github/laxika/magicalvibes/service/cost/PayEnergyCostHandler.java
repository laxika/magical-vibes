package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Pays {@link PayEnergyCost}: the payer gives up that many energy counters (CR 107.14), and the payment is logged. The
 * amount is read against the payer, the cost's source permanent and the announced X ("Pay X {E}", CR 107.3a), as the
 * total cost is determined ({@link #amount}). A player can't pay more energy than they have (CR 118.3).
 */
@Component
public class PayEnergyCostHandler implements CostHandler<PayEnergyCost> {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameLogService gameLogService;

    public PayEnergyCostHandler(@Lazy GameQueryService gameQueryService,
                                @Lazy AmountEvaluationService amountEvaluationService,
                                @Lazy GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.amountEvaluationService = amountEvaluationService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<PayEnergyCost> costType() {
        return PayEnergyCost.class;
    }

    /**
     * The energy {@code cost} asks of the payer with the X {@code xValue}: read against the payer, the cost's source
     * permanent (none for a card off the battlefield) and the X.
     */
    public int amount(CostContext context, PayEnergyCost cost, int xValue) {
        if (cost.amount() instanceof Fixed fixed) {
            return fixed.value();
        }
        return amountEvaluationService.evaluateCost(context.gameData(), cost.amount(), context.payerId(),
                sourcePermanent(context), xValue);
    }

    @Override
    public boolean canPay(CostContext context, PayEnergyCost cost, int xValue) {
        return cannotPayReason(context, cost, xValue) == null;
    }

    @Override
    public CostObjects candidates(CostContext context, PayEnergyCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public void validate(CostContext context, PayEnergyCost cost, int xValue, CostObjects objects) {
        String reason = cannotPayReason(context, cost, xValue);
        if (reason != null) {
            throw new IllegalStateException(reason);
        }
    }

    @Override
    public PaidCost pay(CostContext context, PayEnergyCost cost, int xValue, CostObjects objects) {
        int amount = amount(context, cost, xValue);
        if (amount <= 0) {
            return PaidCost.NOTHING;
        }
        GameData gameData = context.gameData();
        gameData.setPlayerEnergyCounters(context.payerId(),
                gameData.playerEnergyCounters.getOrDefault(context.payerId(), 0) - amount);
        String name = context.payer().getUsername() != null ? context.payer().getUsername()
                : gameData.playerIdToName.getOrDefault(context.payerId(), "Player");
        gameLogService.append(gameData, GameLog.text(name + " pays " + amount + " energy counter(s)."));
        return PaidCost.NOTHING;
    }

    private String cannotPayReason(CostContext context, PayEnergyCost cost, int xValue) {
        int amount = amount(context, cost, xValue);
        if (amount < 0) {
            return "Not enough energy to pay (need " + amount + ")";
        }
        int have = context.gameData().playerEnergyCounters.getOrDefault(context.payerId(), 0);
        if (have < amount) {
            return "Not enough energy to pay (need " + amount + ", have " + have + ")";
        }
        return null;
    }

    private Permanent sourcePermanent(CostContext context) {
        return context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
    }
}
