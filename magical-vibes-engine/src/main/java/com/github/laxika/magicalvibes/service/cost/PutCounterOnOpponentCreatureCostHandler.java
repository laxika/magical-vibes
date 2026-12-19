package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnOpponentCreatureCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pays {@link PutCounterOnOpponentCreatureCost}: cumulative upkeep's "put a counter on a creature an opponent controls"
 * once for each age counter (Sheltering Ancient). The payer chooses a creature for each counter, the same one or
 * others, among the opponents' creatures that can get the counter; one creature named alone gets all of them. The
 * payer puts the counters, so the replacements and "whenever you put counters" abilities see that player's placement.
 */
@Component
public class PutCounterOnOpponentCreatureCostHandler implements CostHandler<PutCounterOnOpponentCreatureCost> {

    private final CounterPaymentSupport support;
    private final GameQueryService gameQueryService;

    public PutCounterOnOpponentCreatureCostHandler(CounterPaymentSupport support,
                                                   @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<PutCounterOnOpponentCreatureCost> costType() {
        return PutCounterOnOpponentCreatureCost.class;
    }

    @Override
    public boolean canPay(CostContext context, PutCounterOnOpponentCreatureCost cost, int xValue) {
        return !candidates(context, cost, xValue).permanentIds().isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, PutCounterOnOpponentCreatureCost cost, int xValue) {
        GameData gameData = context.gameData();
        List<UUID> ids = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(context.payerId())) {
                continue;
            }
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                if (gameQueryService.isCreature(gameData, permanent)
                        && support.canGet(gameData, permanent, cost.counterType())
                        && !gameQueryService.cantBeChosen(gameData, permanent)) {
                    ids.add(permanent.getId());
                }
            }
        }
        return CostObjects.permanents(ids);
    }

    @Override
    public void validate(CostContext context, PutCounterOnOpponentCreatureCost cost, int xValue,
                         CostObjects objects) {
        List<UUID> ids = objects.permanentIds();
        if (ids.isEmpty() || (ids.size() != 1 && ids.size() != cost.count())) {
            throw new IllegalStateException("Must choose a creature an opponent controls for each counter");
        }
        List<UUID> candidates = candidates(context, cost, xValue).permanentIds();
        if (!candidates.containsAll(ids)) {
            throw new IllegalStateException("Must choose a creature an opponent controls that can get the counter");
        }
    }

    @Override
    public PaidCost pay(CostContext context, PutCounterOnOpponentCreatureCost cost, int xValue,
                        CostObjects objects) {
        Map<UUID, Integer> counts = new LinkedHashMap<>();
        if (objects.permanentIds().size() == 1) {
            counts.put(objects.permanentIds().getFirst(), cost.count());
        } else {
            objects.permanentIds().forEach(id -> counts.merge(id, 1, Integer::sum));
        }
        counts.forEach((id, count) -> support.put(context,
                gameQueryService.findPermanentById(context.gameData(), id), cost.counterType(), count));
        return new PaidCost(List.of(), List.copyOf(counts.keySet()), null);
    }
}
