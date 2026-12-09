package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeDistinctNamePermanentsCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Handles activation costs that require sacrificing matching permanents with different names. A permanent with no
 * name, such as a face-down one (CR 708.2), can't be one of them: objects have different names only if each has a
 * name (CR 201.2b).
 */
public class DistinctNamePermanentSacrificeCostHandler implements PermanentChoiceCostHandler {

    private final SacrificeDistinctNamePermanentsCost cost;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameQueryService gameQueryService;
    private final PermanentSacrificeAction sacrificeAction;
    private final List<UUID> chosenSoFar;

    public DistinctNamePermanentSacrificeCostHandler(SacrificeDistinctNamePermanentsCost cost,
                                                     PredicateEvaluationService predicateEvaluationService,
                                                     GameQueryService gameQueryService,
                                                     PermanentSacrificeAction sacrificeAction,
                                                     List<UUID> chosenSoFar) {
        this.cost = cost;
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameQueryService = gameQueryService;
        this.sacrificeAction = sacrificeAction;
        this.chosenSoFar = new ArrayList<>(chosenSoFar == null ? List.of() : chosenSoFar);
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
        if (distinctNames(gameData, matchingPermanents(gameData, playerId)) < cost.count()) {
            throw new IllegalStateException("Not enough permanents with different names to sacrifice (need "
                    + cost.count() + ")");
        }
    }

    @Override
    public List<UUID> getValidChoiceIds(GameData gameData, UUID playerId) {
        int remaining = cost.count() - chosenSoFar.size();
        if (remaining <= 0) {
            return List.of();
        }

        List<Permanent> candidates = matchingPermanents(gameData, playerId);
        Set<String> chosenNames = chosenNames(gameData, playerId);
        return candidates.stream()
                .filter(permanent -> !chosenSoFar.contains(permanent.getId()))
                .filter(permanent -> !chosenNames.contains(nameOf(gameData, permanent)))
                .filter(permanent -> distinctNamesAfterChoice(gameData, candidates, permanent, chosenNames)
                        >= remaining - 1)
                .map(Permanent::getId)
                .toList();
    }

    @Override
    public void validateAndPay(GameData gameData, Player player, Permanent chosen) {
        if (!getValidChoiceIds(gameData, player.getId()).contains(chosen.getId())) {
            throw new IllegalStateException("Must sacrifice artifact tokens with different names");
        }

        chosenSoFar.add(chosen.getId());
        if (chosenSoFar.size() < cost.count()) {
            return;
        }

        List<Permanent> selected = chosenSoFar.stream()
                .map(id -> findPermanent(gameData, player.getId(), id))
                .toList();
        if (selected.stream().anyMatch(permanent -> permanent == null)) {
            throw new IllegalStateException("A selected permanent is no longer available to sacrifice");
        }
        for (Permanent permanent : selected) {
            sacrificeAction.sacrifice(gameData, player, permanent);
        }
    }

    @Override
    public String getPromptMessage(int remaining) {
        return "Choose an artifact token with a different name to sacrifice (" + remaining + " remaining).";
    }

    @Override
    public boolean shouldAutoPayAll(GameData gameData, UUID playerId, int remaining) {
        List<UUID> validIds = getValidChoiceIds(gameData, playerId);
        Set<String> validNames = new HashSet<>();
        for (UUID id : validIds) {
            Permanent permanent = findPermanent(gameData, playerId, id);
            if (permanent != null) {
                validNames.add(nameOf(gameData, permanent));
            }
        }
        return validIds.size() <= remaining && validNames.size() == validIds.size();
    }

    private List<Permanent> matchingPermanents(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return List.of();
        }
        return battlefield.stream()
                .filter(permanent -> nameOf(gameData, permanent) != null)
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, cost.filter()))
                .filter(permanent -> gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                .toList();
    }

    private Set<String> chosenNames(GameData gameData, UUID playerId) {
        Set<String> names = new HashSet<>();
        for (UUID id : chosenSoFar) {
            Permanent permanent = findPermanent(gameData, playerId, id);
            if (permanent != null) {
                names.add(nameOf(gameData, permanent));
            }
        }
        return names;
    }

    private int distinctNamesAfterChoice(GameData gameData, List<Permanent> candidates, Permanent chosen,
                                         Set<String> chosenNames) {
        String chosenName = nameOf(gameData, chosen);
        Set<String> names = new HashSet<>();
        for (Permanent candidate : candidates) {
            String name = nameOf(gameData, candidate);
            if (candidate != chosen
                    && !chosenSoFar.contains(candidate.getId())
                    && !chosenNames.contains(name)
                    && !name.equals(chosenName)) {
                names.add(name);
            }
        }
        return names.size();
    }

    private int distinctNames(GameData gameData, List<Permanent> permanents) {
        return (int) permanents.stream()
                .map(permanent -> nameOf(gameData, permanent))
                .distinct()
                .count();
    }

    /**
     * {@code permanent}'s name as it is now (a name-changing effect applied), or null when it has none: face down
     * (CR 708.2), or a token copied from a face-down permanent.
     */
    private String nameOf(GameData gameData, Permanent permanent) {
        String name = gameQueryService.getEffectiveName(gameData, permanent);
        return name == null || name.isEmpty() ? null : name;
    }

    private static Permanent findPermanent(GameData gameData, UUID playerId, UUID permanentId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return null;
        }
        return battlefield.stream()
                .filter(permanent -> permanent.getId().equals(permanentId))
                .findFirst()
                .orElse(null);
    }
}
