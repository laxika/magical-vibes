package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.RevealHandCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CardRevealService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Pays {@link RevealHandCost}: its payer reveals their whole hand to every player, an empty one too. */
@Component
public class RevealHandCostHandler implements CostHandler<RevealHandCost> {

    private final CardRevealService cardRevealService;

    public RevealHandCostHandler(@Lazy CardRevealService cardRevealService) {
        this.cardRevealService = cardRevealService;
    }

    @Override
    public Class<RevealHandCost> costType() {
        return RevealHandCost.class;
    }

    @Override
    public boolean canPay(CostContext context, RevealHandCost cost, int xValue) {
        return true;
    }

    @Override
    public CostObjects candidates(CostContext context, RevealHandCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> check(CostContext context, RevealHandCost cost, int xValue, CostObjects objects) {
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, RevealHandCost cost, int xValue, CostObjects objects) {
        cardRevealService.revealHandToAllPlayers(context.gameData(), context.payerId());
        return PaidCost.NOTHING;
    }
}
