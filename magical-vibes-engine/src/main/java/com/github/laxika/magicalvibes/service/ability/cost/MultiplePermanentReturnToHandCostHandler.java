package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import java.util.List;
import java.util.UUID;

/**
 * Pays a {@link ReturnPermanentToHandCost} as an activation cost: the activator returns {@code count} permanents they
 * control matching its filter to their owner's hand ("Return a land you control to its owner's hand", "Return two
 * lands you control to their owner's hand"), the ability's source among the candidates when it matches. Only the
 * activator's own permanents can pay it; a cost any player's permanent can pay is a resolution ransom only.
 */
public class MultiplePermanentReturnToHandCostHandler implements PermanentChoiceCostHandler {

    private final ReturnPermanentToHandCost cost;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameQueryService gameQueryService;
    private final PermanentBounceAction bounceAction;

    /**
     * @param cost                       the return cost: its count and filter
     * @param predicateEvaluationService used to evaluate the permanent predicate
     * @param gameQueryService           used to leave out permanents that can't be chosen
     * @param bounceAction               callback that performs the actual return-to-hand
     */
    public MultiplePermanentReturnToHandCostHandler(ReturnPermanentToHandCost cost,
                                                     PredicateEvaluationService predicateEvaluationService,
                                                     GameQueryService gameQueryService,
                                                     PermanentBounceAction bounceAction) {
        if (cost.anyController()) {
            throw new IllegalArgumentException("An activation cost returns only permanents its activator controls");
        }
        if (cost.anyNumber()) {
            throw new IllegalArgumentException("Returning any number of permanents is a spell's additional cost only");
        }
        this.cost = cost;
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameQueryService = gameQueryService;
        this.bounceAction = bounceAction;
    }

    @Override public CardEffect costEffect() { return cost; }
    @Override public int requiredCount() { return cost.count(); }

    @Override
    public void validateCanPay(GameData gameData, UUID playerId) {
        List<UUID> validIds = getValidChoiceIds(gameData, playerId);
        if (validIds.size() < cost.count()) {
            throw new IllegalStateException("Not enough permanents to return to hand (need " + cost.count() + ", have " + validIds.size() + ")");
        }
    }

    @Override
    public List<UUID> getValidChoiceIds(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return List.of();
        return battlefield.stream()
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter()))
                .filter(p -> !gameQueryService.cantBeChosen(gameData, p))
                .map(Permanent::getId)
                .toList();
    }

    @Override
    public void validateAndPay(GameData gameData, Player player, Permanent chosen) {
        if (!predicateEvaluationService.matchesPermanentPredicate(gameData, chosen, cost.filter())) {
            throw new IllegalStateException("Must return a matching permanent");
        }
        if (gameQueryService.cantBeChosen(gameData, chosen)) {
            throw new IllegalStateException("That permanent can't be chosen");
        }
        bounceAction.bounce(gameData, player, chosen);
    }

    @Override
    public String getPromptMessage(int remaining) {
        if (cost.multiple() || cost.description() == null) {
            return "Choose a permanent to return to its owner's hand (" + remaining + " remaining).";
        }
        return "Choose a permanent to return to its owner's hand (" + cost.description() + ").";
    }
}
