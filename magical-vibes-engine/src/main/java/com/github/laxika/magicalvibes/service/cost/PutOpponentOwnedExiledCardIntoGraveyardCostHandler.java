package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pays {@link PutOpponentOwnedExiledCardIntoGraveyardCost}: one exiled card an opponent of the payer owns, chosen by
 * the payer, is put into its owner's graveyard.
 */
@Component
public class PutOpponentOwnedExiledCardIntoGraveyardCostHandler
        implements CostHandler<PutOpponentOwnedExiledCardIntoGraveyardCost> {

    private final GraveyardCardPaymentSupport support;

    public PutOpponentOwnedExiledCardIntoGraveyardCostHandler(GraveyardCardPaymentSupport support) {
        this.support = support;
    }

    @Override
    public Class<PutOpponentOwnedExiledCardIntoGraveyardCost> costType() {
        return PutOpponentOwnedExiledCardIntoGraveyardCost.class;
    }

    @Override
    public boolean canPay(CostContext context, PutOpponentOwnedExiledCardIntoGraveyardCost cost, int xValue) {
        return !candidates(context, cost, xValue).exiledCards().isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, PutOpponentOwnedExiledCardIntoGraveyardCost cost, int xValue) {
        GameData gameData = context.gameData();
        List<Card> cards = new ArrayList<>();
        synchronized (gameData.exiledCards) {
            for (ExiledCardEntry exiled : gameData.exiledCards) {
                if (gameData.playerIds.contains(exiled.ownerId()) && !context.payerId().equals(exiled.ownerId())) {
                    cards.add(exiled.card());
                }
            }
        }
        return CostObjects.exiledCards(cards);
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, PutOpponentOwnedExiledCardIntoGraveyardCost cost,
                                           int xValue) {
        return Optional.of(CostQuestion.exactly(1, candidates(context, cost, xValue),
                "a card an opponent owns in exile",
                "to put into its owner's graveyard"));
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, PutOpponentOwnedExiledCardIntoGraveyardCost cost,
                                        int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain("No card an opponent owns is in exile"));
    }

    @Override
    public Optional<GameText> check(CostContext context, PutOpponentOwnedExiledCardIntoGraveyardCost cost, int xValue,
                                    CostObjects objects) {
        List<Card> cards = objects.exiledCards();
        if (cards.size() != 1 || !candidates(context, cost, xValue).exiledCards().contains(cards.getFirst())) {
            return Optional.of(GameText.plain("Must put a card an opponent owns from exile into its owner's graveyard"
                    + ExileCardsFromGraveyardCostHandler.suffix(context)));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, PutOpponentOwnedExiledCardIntoGraveyardCost cost, int xValue,
                        CostObjects objects) {
        ExiledCardEntry exiled = context.gameData().findExiledCard(objects.exiledCards().getFirst().getId());
        if (exiled == null) {
            throw new IllegalStateException("Card is no longer in exile");
        }
        return PaidCost.ofCards(List.of(support.putExiledCardIntoGraveyard(context, exiled)));
    }
}
