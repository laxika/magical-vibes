package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.effect.PayMulticoloredSourceManaCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Pays {@link PayMulticoloredSourceManaCost}, the playtest {Z}: one mana in its payer's pool that a source able to
 * produce two or more colors made is spent. It is part of the ability's mana payment, so it is paid with the rest of
 * the mana, before it, rather than with the costs paid after the mana (Experiment Five).
 */
@Component
public class PayMulticoloredSourceManaCostHandler implements CostHandler<PayMulticoloredSourceManaCost> {

    @Override
    public Class<PayMulticoloredSourceManaCost> costType() {
        return PayMulticoloredSourceManaCost.class;
    }

    @Override
    public boolean canPay(CostContext context, PayMulticoloredSourceManaCost cost, int xValue) {
        ManaPool pool = context.gameData().playerManaPools.get(context.payerId());
        return pool != null && pool.getSourceManaTotal(ManaSourceTrait.MULTICOLORED) >= 1;
    }

    @Override
    public CostObjects candidates(CostContext context, PayMulticoloredSourceManaCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> check(CostContext context, PayMulticoloredSourceManaCost cost, int xValue,
                                    CostObjects objects) {
        if (!canPay(context, cost, xValue)) {
            return Optional.of(GameText.plain("One mana must come from a source that could produce two or more colors"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, PayMulticoloredSourceManaCost cost, int xValue, CostObjects objects) {
        context.gameData().playerManaPools.get(context.payerId()).removeMulticoloredSourceMana();
        return PaidCost.NOTHING;
    }
}
