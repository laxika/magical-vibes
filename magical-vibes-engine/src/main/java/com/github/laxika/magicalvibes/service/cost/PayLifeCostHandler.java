package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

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
        return canPay(context, cost, xValue, forManaAbility(context));
    }

    /**
     * {@link #canPay(CostContext, PayLifeCost, int)} for a mana ability's cost when {@code manaAbility}: Karn's Sylex
     * doesn't prohibit paying life to activate mana abilities.
     */
    public boolean canPay(CostContext context, PayLifeCost cost, int xValue, boolean manaAbility) {
        return check(context, cost, xValue, manaAbility).isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, PayLifeCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> check(CostContext context, PayLifeCost cost, int xValue, CostObjects objects) {
        return check(context, cost, xValue, forManaAbility(context));
    }

    /** Whether the cost is a mana ability's, or a special action's that is written as an ability (CR 605.1a, 116.2). */
    private static boolean forManaAbility(CostContext context) {
        return context.ability() != null && (AbilityActivationService.isManaAbility(context.ability())
                || context.ability().isSpecialAction());
    }

    /** {@link #check(CostContext, PayLifeCost, int, CostObjects)} for a mana ability's cost when {@code manaAbility}. */
    public Optional<GameText> check(CostContext context, PayLifeCost cost, int xValue, boolean manaAbility) {
        GameData gameData = context.gameData();
        if (amountEvaluationService != null
                && amountEvaluationService.isUnpayableCost(gameData, cost.amount(), context.payerId())) {
            return Optional.of(GameText.plain("This life payment can't be paid"));
        }
        int amount = amount(context, cost, xValue);
        if (amount < 0) {
            return Optional.of(GameText.plain("X cannot be negative"));
        }
        if (amount == 0) {
            return Optional.empty();
        }
        boolean allowed = switch (context.purpose()) {
            case SPELL_CAST -> gameQueryService.canPayLifeForCosts(gameData, context.payerId());
            case ACTIVATION -> gameQueryService.canPayLifeForCosts(gameData, manaAbility)
                    && gameQueryService.canPlayerLoseLife(gameData, context.payerId());
            case SPECIAL_ACTION, RESOLUTION -> gameQueryService.canPlayerLoseLife(gameData, context.payerId());
        };
        if (!allowed) {
            if (context.purpose() == CostPurpose.SPECIAL_ACTION) {
                return Optional.of(GameText.plain("Cannot pay life to turn the permanent face up"));
            }
            return Optional.of(GameText.plain(context.purpose() == CostPurpose.SPELL_CAST && context.source() != null
                    ? "Players can't pay life to cast " + context.source().getName()
                    : "Players can't pay life to activate abilities"));
        }
        int life = gameData.getLife(context.payerId());
        if (life < amount) {
            return Optional.of(GameText.plain("Not enough life to pay " + amount + " life (have " + life + ")"));
        }
        return Optional.empty();
    }

    /** An X as large as the payer's life, none when they can't pay life (CR 119.4, 119.8). */
    @Override
    public Optional<XBounds> xBounds(CostContext context, PayLifeCost cost, CostObjects free) {
        return cost.amount() instanceof XValue
                ? Optional.of(new XBounds(0, gameQueryService.canPayLifeForCosts(context.gameData(), context.payerId())
                ? Math.max(0, context.gameData().getLife(context.payerId())) : 0, true))
                : Optional.empty();
    }

    @Override
    public int lifePaid(CostContext context, PayLifeCost cost, int xValue) {
        return Math.max(0, amount(context, cost, xValue));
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

    private Permanent sourcePermanent(CostContext context) {
        return context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
    }
}
