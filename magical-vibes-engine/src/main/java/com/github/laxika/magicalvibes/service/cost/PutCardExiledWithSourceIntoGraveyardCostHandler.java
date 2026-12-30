package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.PutCardExiledWithSourceIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link PutCardExiledWithSourceIntoGraveyardCost}: one card exiled with the ability's source permanent (and
 * matching the cost's filter), chosen by the payer, is put into its owner's graveyard. With no source permanent there
 * is no such card.
 */
@Component
public class PutCardExiledWithSourceIntoGraveyardCostHandler
        implements CostHandler<PutCardExiledWithSourceIntoGraveyardCost> {

    private final GraveyardCardPaymentSupport support;
    private final PredicateEvaluationService predicateEvaluationService;

    public PutCardExiledWithSourceIntoGraveyardCostHandler(GraveyardCardPaymentSupport support,
                                                           PredicateEvaluationService predicateEvaluationService) {
        this.support = support;
        this.predicateEvaluationService = predicateEvaluationService;
    }

    @Override
    public Class<PutCardExiledWithSourceIntoGraveyardCost> costType() {
        return PutCardExiledWithSourceIntoGraveyardCost.class;
    }

    @Override
    public boolean canPay(CostContext context, PutCardExiledWithSourceIntoGraveyardCost cost, int xValue) {
        return !candidates(context, cost, xValue).exiledCards().isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, PutCardExiledWithSourceIntoGraveyardCost cost, int xValue) {
        if (context.sourcePermanentId() == null || context.source() == null) {
            return CostObjects.NONE;
        }
        GameData gameData = context.gameData();
        List<Card> cards = gameData.getCardsExiledWith(context.sourcePermanentId(), context.source()).stream()
                .filter(card -> cost.filter() == null || predicateEvaluationService.matchesCardPredicate(
                        card, cost.filter(), context.source().getId(), gameData,
                        gameData.findExiledCard(card.getId()).ownerId()))
                .toList();
        return CostObjects.exiledCards(cards);
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, PutCardExiledWithSourceIntoGraveyardCost cost,
                                           int xValue) {
        return Optional.of(CostQuestion.exactly(1, candidates(context, cost, xValue),
                "a card exiled with this permanent", "to put into its owner's graveyard"));
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, PutCardExiledWithSourceIntoGraveyardCost cost,
                                        int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain("No card is exiled with this permanent"));
    }

    @Override
    public Optional<GameText> check(CostContext context, PutCardExiledWithSourceIntoGraveyardCost cost, int xValue,
                                    CostObjects objects) {
        List<Card> cards = objects.exiledCards();
        if (cards.size() != 1) {
            return Optional.of(GameText.plain("Choose a card exiled with this permanent"));
        }
        if (!candidates(context, cost, xValue).exiledCards().contains(cards.getFirst())) {
            return Optional.of(GameText.plain(cost.filter() == null
                    ? "Card was not exiled with this permanent"
                    : "Exiled card does not match the cost restriction"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, PutCardExiledWithSourceIntoGraveyardCost cost, int xValue,
                        CostObjects objects) {
        ExiledCardEntry exiled = context.gameData().findExiledCard(objects.exiledCards().getFirst().getId());
        if (exiled == null) {
            throw new IllegalStateException("Card is no longer in exile");
        }
        return PaidCost.ofCards(List.of(support.putExiledCardIntoGraveyard(context, exiled)));
    }
}
