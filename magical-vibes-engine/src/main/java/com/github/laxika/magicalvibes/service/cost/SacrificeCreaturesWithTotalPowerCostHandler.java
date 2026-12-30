package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link SacrificeCreaturesWithTotalPowerCost} (ransom): any number of the payer's creatures they could sacrifice
 * whose total power reaches the amount, sacrificed together. A selection that doesn't reach it is no payment
 * (CR 118.3); the most a selection can reach is the sum of the positive powers.
 */
@Component
public class SacrificeCreaturesWithTotalPowerCostHandler implements CostHandler<SacrificeCreaturesWithTotalPowerCost> {

    private static final PermanentIsCreaturePredicate CREATURE = new PermanentIsCreaturePredicate();

    private final PermanentSacrificePaymentSupport support;
    private final GameQueryService gameQueryService;

    public SacrificeCreaturesWithTotalPowerCostHandler(PermanentSacrificePaymentSupport support,
                                                       @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<SacrificeCreaturesWithTotalPowerCost> costType() {
        return SacrificeCreaturesWithTotalPowerCost.class;
    }

    @Override
    public boolean canPay(CostContext context, SacrificeCreaturesWithTotalPowerCost cost, int xValue) {
        GameData gameData = context.gameData();
        return support.candidates(context, CREATURE, false).stream()
                .mapToInt(permanent -> Math.max(0, gameQueryService.getEffectivePower(gameData, permanent)))
                .sum() >= cost.totalPower();
    }

    @Override
    public CostObjects candidates(CostContext context, SacrificeCreaturesWithTotalPowerCost cost, int xValue) {
        return CostObjects.permanents(support.candidates(context, CREATURE, false).stream()
                .map(Permanent::getId)
                .toList());
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, SacrificeCreaturesWithTotalPowerCost cost,
                                           int xValue) {
        return Optional.of(new CostQuestion(candidates(context, cost, xValue), 1, Integer.MAX_VALUE, cost.totalPower(),
                null, 0, "creatures with total power " + cost.totalPower() + " or greater", "to sacrifice"));
    }

    @Override
    public List<UUID> sacrificed(CostContext context, SacrificeCreaturesWithTotalPowerCost cost, CostObjects objects) {
        return objects.permanentIds();
    }

    @Override
    public Optional<GameText> check(CostContext context, SacrificeCreaturesWithTotalPowerCost cost, int xValue,
                                    CostObjects objects) {
        List<UUID> ids = objects.permanentIds();
        if (new HashSet<>(ids).size() != ids.size()) {
            return Optional.of(GameText.plain("A permanent was chosen twice"));
        }
        if (!candidates(context, cost, xValue).permanentIds().containsAll(ids)) {
            return Optional.of(GameText.plain("A selected creature can't be sacrificed for this cost"));
        }
        GameData gameData = context.gameData();
        int total = ids.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .mapToInt(permanent -> gameQueryService.getEffectivePower(gameData, permanent))
                .sum();
        if (total < cost.totalPower()) {
            return Optional.of(GameText.plain("Selected creatures have total power below " + cost.totalPower()));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, SacrificeCreaturesWithTotalPowerCost cost, int xValue,
                        CostObjects objects) {
        return support.sacrifice(context, objects.permanentIds().stream()
                .map(id -> gameQueryService.findPermanentById(context.gameData(), id))
                .filter(Objects::nonNull)
                .filter(permanent -> context.payerId().equals(
                        gameQueryService.findPermanentController(context.gameData(), permanent.getId())))
                .toList());
    }
}
