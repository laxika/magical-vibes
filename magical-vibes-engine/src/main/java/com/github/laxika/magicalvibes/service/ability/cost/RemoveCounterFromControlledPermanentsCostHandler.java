package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveOneOrMoreCountersFromControlledPermanentsCost;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import java.util.List;
import java.util.UUID;

/**
 * Handles variable counter costs paid from matching permanents the activating player controls: X counters from among
 * them, or, with {@link RemoveOneOrMoreCountersFromControlledPermanentsCost#fromOnePermanent()}, all X from the one
 * permanent chosen. X = 0 is a cost paid by removing nothing when the cost allows it. A cost of any kind of counter
 * removes, from a permanent with several kinds, the kind its payer picks for each counter
 * ({@link #needsKindChoice}, {@code GameData.chosenCostCounterTypes}). Stun counters an opponent's Fear of Sleep
 * Paralysis keeps on a permanent can't pay it (CR 118.3, {@link GameQueryService#removableCounterCount}).
 */
public class RemoveCounterFromControlledPermanentsCostHandler implements PermanentChoiceCostHandler {

    private final RemoveOneOrMoreCountersFromControlledPermanentsCost cost;
    private final int requiredCount;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private int pendingBulkRemoval;
    private boolean payAllCountersOnChosenPermanent;
    private int lastRemoved = 1;

    public RemoveCounterFromControlledPermanentsCostHandler(
            RemoveOneOrMoreCountersFromControlledPermanentsCost cost,
            int xValue,
            PredicateEvaluationService predicateEvaluationService,
            GameLogService gameLogService,
            GameQueryService gameQueryService) {
        this.cost = cost;
        this.requiredCount = xValue;
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameLogService = gameLogService;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public CardEffect costEffect() {
        return cost;
    }

    @Override
    public int requiredCount() {
        return requiredCount;
    }

    @Override
    public void validateCanPay(GameData gameData, UUID playerId) {
        if (requiredCount < 1 && !cost.allowsZero()) {
            throw new IllegalStateException("Must remove at least one " + counterLabel() + " counter");
        }
        if (requiredCount < 1) {
            return;
        }
        if (cost.fromOnePermanent() ? getValidChoiceIds(gameData, playerId).isEmpty()
                : totalCounters(gameData, playerId) < requiredCount) {
            throw new IllegalStateException(cost.fromOnePermanent()
                    ? "No matching permanent has " + requiredCount + " " + counterLabel() + " counters"
                    : "Not enough " + counterLabel() + " counters on matching permanents");
        }
    }

    @Override
    public List<UUID> getValidChoiceIds(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return List.of();
        }
        int minimum = cost.fromOnePermanent() ? Math.max(1, requiredCount) : 1;
        return battlefield.stream()
                .filter(p -> matchesFilter(gameData, p))
                .filter(p -> counterCount(gameData, p) >= minimum)
                .map(Permanent::getId)
                .toList();
    }

    @Override
    public void validateAndPay(GameData gameData, Player player, Permanent chosen) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(player.getId());
        if (battlefield == null || !battlefield.contains(chosen)) {
            throw new IllegalStateException("Must choose a permanent you control");
        }
        if (!matchesFilter(gameData, chosen)) {
            throw new IllegalStateException("Permanent does not match the counter-removal restriction");
        }

        int available = counterCount(gameData, chosen);
        int toRemove = cost.fromOnePermanent() ? requiredCount
                : pendingBulkRemoval > 0 ? pendingBulkRemoval
                : payAllCountersOnChosenPermanent ? available : 1;
        pendingBulkRemoval = 0;
        if (available < toRemove) {
            throw new IllegalStateException("Not enough " + counterLabel() + " counters on the chosen permanent");
        }

        removeCounters(gameData, chosen, toRemove, gameData.chosenCostCounterTypes);
        gameData.reportCountersRemoved(chosen);
        lastRemoved = toRemove;
        String counterWord = toRemove == 1
                ? "a " + counterLabel() + " counter"
                : toRemove + " " + counterLabel() + " counters";
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " removes " + counterWord + " from ", chosen.getCard(), " as a cost."));
    }

    @Override
    public String getPromptMessage(int remaining) {
        if (cost.fromOnePermanent()) {
            return "Choose a permanent to remove " + remaining + " " + counterLabel() + " counters from.";
        }
        return "Choose a permanent to remove a " + counterLabel() + " counter from ("
                + remaining + " remaining).";
    }

    @Override
    public int lastPaymentWeight() {
        return lastRemoved;
    }

    @Override
    public boolean canPayRemaining(GameData gameData, UUID playerId, int remaining) {
        if (cost.fromOnePermanent()) {
            return !getValidChoiceIds(gameData, playerId).isEmpty();
        }
        return totalCounters(gameData, playerId) >= remaining;
    }

    @Override
    public boolean shouldAutoPayAll(GameData gameData, UUID playerId, int remaining) {
        List<UUID> validIds = getValidChoiceIds(gameData, playerId);
        if (cost.fromOnePermanent()) {
            return validIds.size() == 1;
        }
        if (validIds.size() == 1) {
            Permanent only = findPermanent(gameData, validIds.getFirst());
            if (only != null && counterCount(gameData, only) >= remaining) {
                pendingBulkRemoval = remaining;
                return true;
            }
        }
        if (totalCounters(gameData, playerId) == remaining) {
            payAllCountersOnChosenPermanent = true;
            return true;
        }
        return false;
    }

    /**
     * Whether paying with {@code chosen} needs its payer to pick the kind of each counter removed: a cost of any kind of
     * counter, all X from the one chosen permanent, where that permanent has several kinds and more counters than X.
     */
    public boolean needsKindChoice(GameData gameData, Permanent chosen) {
        return cost.counterType() == CounterType.ANY && cost.fromOnePermanent() && requiredCount > 0
                && removableKinds(gameData, chosen).size() > 1 && counterCount(gameData, chosen) > requiredCount;
    }

    /** The kinds of counter on {@code permanent} this cost could remove, in {@link CounterType} order. */
    public List<CounterType> removableKinds(GameData gameData, Permanent permanent) {
        return gameQueryService.removableCounterKinds(gameData, permanent, 1).stream()
                .filter(type -> cost.counterType() == CounterType.ANY || type == cost.counterType())
                .toList();
    }

    private boolean matchesFilter(GameData gameData, Permanent permanent) {
        return !gameQueryService.cantBeChosen(gameData, permanent)
                && (cost.permanentPredicate() == null
                || predicateEvaluationService.matchesPermanentPredicate(
                gameData, permanent, cost.permanentPredicate()));
    }

    private int totalCounters(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return 0;
        }
        return battlefield.stream()
                .filter(p -> matchesFilter(gameData, p))
                .mapToInt(p -> counterCount(gameData, p))
                .sum();
    }

    private int counterCount(GameData gameData, Permanent permanent) {
        if (cost.counterType() != CounterType.ANY) {
            return gameQueryService.removableCounterCount(gameData, permanent, cost.counterType());
        }
        return gameQueryService.removableCounterTotal(gameData, permanent);
    }

    private void removeCounters(GameData gameData, Permanent permanent, int count, List<CounterType> pickedKinds) {
        if (cost.counterType() != CounterType.ANY) {
            permanent.setCounterCount(cost.counterType(), permanent.getCounterCount(cost.counterType()) - count);
            return;
        }
        if (pickedKinds != null && pickedKinds.size() == count) {
            for (CounterType kind : pickedKinds) {
                if (gameQueryService.removableCounterCount(gameData, permanent, kind)
                        < java.util.Collections.frequency(pickedKinds, kind)) {
                    throw new IllegalStateException("Not enough " + counterLabel() + " counters on the chosen permanent");
                }
            }
            for (CounterType kind : pickedKinds) {
                permanent.setCounterCount(kind, permanent.getCounterCount(kind) - 1);
            }
            return;
        }

        int remaining = count;
        for (CounterType counterType : CounterType.values()) {
            if (counterType == CounterType.ANY || counterType == CounterType.SILVER) {
                continue;
            }
            int removed = Math.min(gameQueryService.removableCounterCount(gameData, permanent, counterType), remaining);
            if (removed > 0) {
                permanent.setCounterCount(counterType, permanent.getCounterCount(counterType) - removed);
                remaining -= removed;
            }
            if (remaining == 0) {
                return;
            }
        }
        throw new IllegalStateException("Not enough counters on the chosen permanent");
    }

    private Permanent findPermanent(GameData gameData, UUID id) {
        return gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> permanent.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    private String counterLabel() {
        return switch (cost.counterType()) {
            case PLUS_ONE_PLUS_ONE -> "+1/+1";
            case MINUS_ONE_MINUS_ONE -> "-1/-1";
            case CHARGE -> "charge";
            default -> cost.counterType().name().toLowerCase().replace('_', ' ');
        };
    }
}
