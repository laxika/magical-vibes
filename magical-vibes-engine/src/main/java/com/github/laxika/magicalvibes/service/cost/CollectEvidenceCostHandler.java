package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CountWords;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pays {@link CollectEvidenceCost}: any number of the payer's graveyard cards (matching its filter) whose total value
 * (mana value, or the colored mana symbols it counts) reaches the minimum, exiled as one graveyard-leave batch. A cost
 * that collects evidence raises the evidence-collected event for every purpose (CR 701.59a); one that only counts the
 * same way (Baron Helmut Zemo's black mana symbols) is not collecting evidence and raises none.
 *
 * <p>The minimum of a cost read from its target's mana value ({@link CollectEvidenceCost#usesTargetManaValue()}) is
 * resolved by its caller and passed as {@code xValue}; every other cost has its own minimum.
 */
@Component
public class CollectEvidenceCostHandler implements CostHandler<CollectEvidenceCost> {

    private final GraveyardCardPaymentSupport support;

    public CollectEvidenceCostHandler(GraveyardCardPaymentSupport support) {
        this.support = support;
    }

    @Override
    public Class<CollectEvidenceCost> costType() {
        return CollectEvidenceCost.class;
    }

    /** The total value the cards must reach. */
    public static int minimum(CollectEvidenceCost cost, int xValue) {
        return cost.usesTargetManaValue() ? xValue : cost.minimumManaValue();
    }

    /** What {@code card} counts toward the cost's total: its mana value, or its colored mana symbols. */
    public static int value(GameData gameData, Card card, CollectEvidenceCost cost) {
        if (cost.manaSymbolColor() == null) {
            return gameData.manaValueOf(card);
        }
        ManaCost manaCost = gameData.combinedManaCostOf(card);
        return manaCost == null ? 0 : manaCost.countColorSymbols(cost.manaSymbolColor());
    }

    @Override
    public boolean canPay(CostContext context, CollectEvidenceCost cost, int xValue) {
        return total(context.gameData(), candidates(context, cost, xValue).graveyardCards(), cost)
                >= minimum(cost, xValue);
    }

    @Override
    public CostObjects candidates(CostContext context, CollectEvidenceCost cost, int xValue) {
        return CostObjects.graveyardCards(support.graveyardCards(context, context.payerId(), cost.cardFilter()));
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, CollectEvidenceCost cost, int xValue) {
        int minimum = minimum(cost, xValue);
        return Optional.of(new CostQuestion(candidates(context, cost, xValue), cost.optional() || minimum == 0 ? 0 : 1,
                Integer.MAX_VALUE, 0, minimum, 0, cost.manaSymbolColor() == null
                ? "cards with total mana value " + minimum + " or greater"
                : "cards with " + CountWords.of(minimum) + " or more " + cost.manaSymbolColor().name().toLowerCase()
                + " mana symbols among them",
                "to exile from your graveyard" + (cost.triggersCollectEvidence() ? " to collect evidence" : "")));
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, CollectEvidenceCost cost, int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain("Not enough value in graveyard to pay the evidence cost (need "
                + minimum(cost, xValue) + ")"));
    }

    @Override
    public Optional<GameText> check(CostContext context, CollectEvidenceCost cost, int xValue, CostObjects objects) {
        List<Card> cards = objects.graveyardCards();
        Set<Card> distinct = Collections.newSetFromMap(new IdentityHashMap<>());
        distinct.addAll(cards);
        if (distinct.size() != cards.size()) {
            return Optional.of(GameText.plain("Duplicate graveyard cards chosen to collect evidence"
                    + ExileCardsFromGraveyardCostHandler.suffix(context)));
        }
        Set<Card> candidates = Collections.newSetFromMap(new IdentityHashMap<>());
        candidates.addAll(candidates(context, cost, xValue).graveyardCards());
        if (!candidates.containsAll(distinct)) {
            return Optional.of(GameText.plain("Selected card cannot be used to collect evidence"
                    + ExileCardsFromGraveyardCostHandler.suffix(context)));
        }
        int minimum = minimum(cost, xValue);
        if (total(context.gameData(), cards, cost) < minimum) {
            return Optional.of(GameText.plain("Must collect evidence " + minimum
                    + ExileCardsFromGraveyardCostHandler.suffix(context)));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, CollectEvidenceCost cost, int xValue, CostObjects objects) {
        List<Card> exiled = support.exile(context, objects.graveyardCards());
        if (cost.triggersCollectEvidence()) {
            ActionEvents.evidenceCollected(context.gameData(), context.payerId());
        }
        return PaidCost.ofCards(exiled);
    }

    private static int total(GameData gameData, List<Card> cards, CollectEvidenceCost cost) {
        return cards.stream().mapToInt(card -> value(gameData, card, cost)).sum();
    }
}
