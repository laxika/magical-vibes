package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import java.util.List;
import java.util.UUID;

/**
 * Handles removing allowed counters from permanents the activating player controls. Stun counters an opponent's Fear
 * of Sleep Paralysis keeps on a permanent can't pay it (CR 118.3, {@link GameQueryService#removableCounterCount}).
 */
public class RemoveCounterFromPermanentCostHandler implements PermanentChoiceCostHandler {

    private final RemoveCounterFromControlledPermanentCost cost;
    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameQueryService gameQueryService;
    private final UUID sourcePermanentId;
    private int pendingBulkRemoval;
    private boolean autoPayAll;
    private int lastRemoved = 1;

    public RemoveCounterFromPermanentCostHandler(RemoveCounterFromControlledPermanentCost cost,
                                                 GameLogService gameLogService,
                                                 PredicateEvaluationService predicateEvaluationService,
                                                 GameQueryService gameQueryService,
                                                 UUID sourcePermanentId) {
        this.cost = cost;
        this.gameLogService = gameLogService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameQueryService = gameQueryService;
        this.sourcePermanentId = sourcePermanentId;
    }

    @Override
    public CardEffect costEffect() {
        return cost;
    }

    @Override
    public int requiredCount() {
        return cost.count();
    }

    @Override
    public void validateCanPay(GameData gameData, UUID playerId) {
        int available = totalCounters(gameData, playerId);
        if (available < cost.count()) {
            if (available == 0) {
                throw new IllegalStateException("No permanent you control has a counter to remove");
            }
            throw new IllegalStateException("Not enough counters to remove (need "
                    + cost.count() + ", have " + available + ")");
        }
    }

    @Override
    public List<UUID> getValidChoiceIds(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return List.of();
        }
        return battlefield.stream()
                .filter(p -> !isExcludedSource(p))
                .filter(p -> !gameQueryService.cantBeChosen(gameData, p))
                .filter(p -> cost.permanentPredicate() == null
                        || predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.permanentPredicate()))
                .filter(p -> !removableKinds(gameData, p).isEmpty())
                .map(Permanent::getId)
                .toList();
    }

    @Override
    public void validateAndPay(GameData gameData, Player player, Permanent chosen) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(player.getId());
        if (battlefield == null || !battlefield.contains(chosen)) {
            throw new IllegalStateException("Must choose a permanent you control");
        }
        if (isExcludedSource(chosen)) {
            throw new IllegalStateException("Cannot remove counters from this permanent");
        }
        if (gameQueryService.cantBeChosen(gameData, chosen)) {
            throw new IllegalStateException("That permanent can't be chosen");
        }
        if (cost.permanentPredicate() != null
                && !predicateEvaluationService.matchesPermanentPredicate(gameData, chosen, cost.permanentPredicate())) {
            throw new IllegalStateException("Permanent does not match the counter-removal restriction");
        }
        int available = totalCounters(gameData, chosen);
        if (available == 0) {
            throw new IllegalStateException("Permanent has no counter to remove");
        }

        int toRemove;
        if (pendingBulkRemoval > 0) {
            toRemove = pendingBulkRemoval;
            pendingBulkRemoval = 0;
        } else if (autoPayAll) {
            toRemove = available;
        } else {
            toRemove = 1;
        }
        if (available < toRemove) {
            throw new IllegalStateException("Not enough counters on the chosen permanent");
        }

        CounterType pickedType = gameData.chosenCostCounterType;
        if (toRemove == 1 && pickedType != null && removableKinds(gameData, chosen).contains(pickedType)) {
            chosen.setCounterCount(pickedType, chosen.getCounterCount(pickedType) - 1);
            if (pickedType == CounterType.OIL) {
                gameData.recordOilCounterRemoved(chosen, 1);
            }
        } else {
            removeCounters(gameData, chosen, toRemove);
        }
        gameData.reportCountersRemoved(chosen);
        lastRemoved = toRemove;
        String counterWord = toRemove == 1 ? "a counter" : toRemove + " counters";
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " removes " + counterWord + " from ", chosen.getCard(), " as a cost."));
    }

    @Override
    public String getPromptMessage(int remaining) {
        return "Choose a permanent to remove a counter from (" + remaining + " remaining).";
    }

    @Override
    public int lastPaymentWeight() {
        return lastRemoved;
    }

    @Override
    public boolean canPayRemaining(GameData gameData, UUID playerId, int remaining) {
        return totalCounters(gameData, playerId) >= remaining;
    }

    @Override
    public boolean shouldAutoPayAll(GameData gameData, UUID playerId, int remaining) {
        List<UUID> validIds = getValidChoiceIds(gameData, playerId);
        if (validIds.size() == 1) {
            Permanent only = findPermanent(gameData, validIds.getFirst());
            // With more counters than required and several kinds to pick from, the controller chooses
            // which counters are removed, so the bulk removal is not forced.
            if (only != null && totalCounters(gameData, only) >= remaining
                    && (totalCounters(gameData, only) == remaining || removableKinds(gameData, only).size() == 1)) {
                pendingBulkRemoval = remaining;
                return true;
            }
        }
        if (totalCounters(gameData, playerId) == remaining) {
            autoPayAll = true;
            return true;
        }
        return false;
    }

    /**
     * The kinds of counter on {@code permanent} this cost could remove, in {@link CounterType}
     * order. More than one means the controller must choose which kind to remove.
     */
    public List<CounterType> removableKinds(GameData gameData, Permanent permanent) {
        return gameQueryService.removableCounterKinds(gameData, permanent, 1).stream()
                .filter(cost::allows)
                .toList();
    }

    private int totalCounters(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return 0;
        }
        return battlefield.stream()
                .filter(p -> !isExcludedSource(p))
                .filter(p -> !gameQueryService.cantBeChosen(gameData, p))
                .filter(p -> cost.permanentPredicate() == null
                        || predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.permanentPredicate()))
                .mapToInt(p -> totalCounters(gameData, p))
                .sum();
    }

    private int totalCounters(GameData gameData, Permanent permanent) {
        return removableKinds(gameData, permanent).stream()
                .mapToInt(kind -> gameQueryService.removableCounterCount(gameData, permanent, kind))
                .sum();
    }

    private Permanent findPermanent(GameData gameData, UUID id) {
        return gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> permanent.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    private boolean isExcludedSource(Permanent permanent) {
        return cost.excludeSource() && sourcePermanentId != null
                && sourcePermanentId.equals(permanent.getId());
    }

    private void removeCounters(GameData gameData, Permanent permanent, int count) {
        int remaining = count;
        for (CounterType counterType : CounterType.values()) {
            if (remaining == 0 || counterType == CounterType.ANY || counterType == CounterType.SILVER
                    || !cost.allows(counterType)) {
                continue;
            }
            int removed = Math.min(gameQueryService.removableCounterCount(gameData, permanent, counterType), remaining);
            if (removed > 0) {
                permanent.setCounterCount(counterType, permanent.getCounterCount(counterType) - removed);
                if (counterType == CounterType.OIL) {
                    gameData.recordOilCounterRemoved(permanent, removed);
                }
                remaining -= removed;
            }
        }
    }
}
