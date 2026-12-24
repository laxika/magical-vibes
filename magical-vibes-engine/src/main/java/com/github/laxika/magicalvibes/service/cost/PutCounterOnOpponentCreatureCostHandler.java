package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnOpponentCreatureCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    public Optional<GameText> check(CostContext context, PutCounterOnOpponentCreatureCost cost, int xValue,
                                    CostObjects objects) {
        List<UUID> ids = objects.permanentIds();
        if (ids.isEmpty() || (ids.size() != 1 && ids.size() != cost.count())) {
            return Optional.of(GameText.plain("Must choose a creature an opponent controls for each counter"));
        }
        List<UUID> candidates = candidates(context, cost, xValue).permanentIds();
        if (!candidates.containsAll(ids)) {
            return Optional.of(GameText.plain("Must choose a creature an opponent controls that can get the counter"));
        }
        return Optional.empty();
    }

    @Override
    public List<ChoiceContext.PlannedCounters> countersPut(CostContext context, PutCounterOnOpponentCreatureCost cost, int xValue,
                                                           CostObjects objects) {
        Map<UUID, Integer> counts = counts(cost, objects);
        return counts.entrySet().stream().flatMap(count -> support.placement(context,
                gameQueryService.findPermanentById(context.gameData(), count.getKey()), cost.counterType(),
                count.getValue()).stream()).toList();
    }

    /** How many counters each creature {@code objects} names gets: every one on the only one named, or one a naming. */
    private static Map<UUID, Integer> counts(PutCounterOnOpponentCreatureCost cost, CostObjects objects) {
        Map<UUID, Integer> counts = new LinkedHashMap<>();
        if (objects.permanentIds().size() == 1) {
            counts.put(objects.permanentIds().getFirst(), cost.count());
        } else {
            objects.permanentIds().forEach(id -> counts.merge(id, 1, Integer::sum));
        }
        return counts;
    }

    @Override
    public PaidCost pay(CostContext context, PutCounterOnOpponentCreatureCost cost, int xValue,
                        CostObjects objects) {
        support.put(context, countersPut(context, cost, xValue, objects));
        return new PaidCost(List.of(), List.copyOf(counts(cost, objects).keySet()), null);
    }
}
