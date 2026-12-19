package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Pays {@link PayLifeCost}: the payer loses the life it asks for, through the life-payment action with its replacements
 * and its "you lose life" and "you pay life" events ({@link LifeSupport#applyLifePayment}), which also logs it. The
 * amount is read as the total cost is determined (CR 601.2f, 602.2b): against the payer, the source permanent and the
 * announced X ({@link #amount}); a resolution's cost is read before it is asked, so it is fixed by then.
 *
 * <p>A positive amount can be paid only while the payer's life total is at least that much (CR 119.4) and they can lose
 * life (CR 119.8); a cast or activation also not under a "players can't pay life to cast spells or activate abilities"
 * prohibition (Angel of Jubilation, Karn's Sylex: {@link #canPay(CostContext, PayLifeCost, int, boolean)} for a mana
 * ability). Paying 0 life is no payment. A resolution's payment is recorded as its {@code PAY_LIFE} step, which "that
 * much" reads. The Lich's Duel Mastery sacrifice a payment would cause is asked about by the caller before it pays,
 * together with the payment's other departures (CR 616.1).
 */
@Component
public class PayLifeCostHandler implements CostHandler<PayLifeCost> {

    private final LifeSupport lifeSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;

    public PayLifeCostHandler(@Lazy LifeSupport lifeSupport, @Lazy GameQueryService gameQueryService,
                              @Lazy AmountEvaluationService amountEvaluationService) {
        this.lifeSupport = lifeSupport;
        this.gameQueryService = gameQueryService;
        this.amountEvaluationService = amountEvaluationService;
    }

    @Override
    public Class<PayLifeCost> costType() {
        return PayLifeCost.class;
    }

    /**
     * The life {@code cost} asks of the payer with the X {@code xValue}: read against the payer, the cost's source
     * permanent ("for each velocity counter on this enchantment"; none for a card off the battlefield) and the X.
     */
    public int amount(CostContext context, PayLifeCost cost, int xValue) {
        if (cost.amount() instanceof Fixed fixed) {
            return fixed.value();
        }
        return amountEvaluationService.evaluateCost(context.gameData(), cost.amount(), context.payerId(),
                sourcePermanent(context), xValue);
    }

    @Override
    public boolean canPay(CostContext context, PayLifeCost cost, int xValue) {
        return canPay(context, cost, xValue, false);
    }

    /**
     * {@link #canPay(CostContext, PayLifeCost, int)} for a mana ability's cost when {@code manaAbility}: Karn's Sylex
     * doesn't prohibit paying life to activate mana abilities.
     */
    public boolean canPay(CostContext context, PayLifeCost cost, int xValue, boolean manaAbility) {
        return cannotPayReason(context, cost, xValue, manaAbility) == null;
    }

    @Override
    public CostObjects candidates(CostContext context, PayLifeCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public void validate(CostContext context, PayLifeCost cost, int xValue, CostObjects objects) {
        validate(context, cost, xValue, false);
    }

    /** {@link #validate(CostContext, PayLifeCost, int, CostObjects)} for a mana ability's cost when {@code manaAbility}. */
    public void validate(CostContext context, PayLifeCost cost, int xValue, boolean manaAbility) {
        String reason = cannotPayReason(context, cost, xValue, manaAbility);
        if (reason != null) {
            throw new IllegalStateException(reason);
        }
    }

    @Override
    public PaidCost pay(CostContext context, PayLifeCost cost, int xValue, CostObjects objects) {
        int amount = amount(context, cost, xValue);
        if (amount <= 0) {
            return PaidCost.NOTHING;
        }
        GameData gameData = context.gameData();
        Permanent source = sourcePermanent(context);
        GameText paidFor = source != null ? GameText.of(FaceDownVisibility.ref(gameData, source))
                : GameText.plain(context.source() == null ? "a cost" : context.source().getName());
        lifeSupport.applyLifePayment(gameData, context.payerId(), amount, paidFor);
        if (context.entry() != null) {
            // "That much" after "you may pay life" reads the life paid (Madame Null, Power Broker).
            context.entry().recordStep(StepKind.PAY_LIFE, StepOutcome.ofAmounts(Map.of(context.payerId(), amount)));
        }
        return PaidCost.NOTHING;
    }

    private String cannotPayReason(CostContext context, PayLifeCost cost, int xValue, boolean manaAbility) {
        GameData gameData = context.gameData();
        if (amountEvaluationService != null
                && amountEvaluationService.isUnpayableCost(gameData, cost.amount(), context.payerId())) {
            return "This life payment can't be paid";
        }
        int amount = amount(context, cost, xValue);
        if (amount < 0) {
            return "X cannot be negative";
        }
        if (amount == 0) {
            return null;
        }
        boolean allowed = switch (context.purpose()) {
            case SPELL_CAST -> gameQueryService.canPayLifeForCosts(gameData, context.payerId());
            case ACTIVATION -> gameQueryService.canPayLifeForCosts(gameData, manaAbility)
                    && gameQueryService.canPlayerLoseLife(gameData, context.payerId());
            case RESOLUTION -> gameQueryService.canPlayerLoseLife(gameData, context.payerId());
        };
        if (!allowed) {
            return context.purpose() == CostPurpose.SPELL_CAST && context.source() != null
                    ? "Players can't pay life to cast " + context.source().getName()
                    : "Players can't pay life to activate abilities";
        }
        int life = gameData.getLife(context.payerId());
        if (life < amount) {
            return "Not enough life to pay " + amount + " life (have " + life + ")";
        }
        return null;
    }

    private Permanent sourcePermanent(CostContext context) {
        return context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
    }
}
