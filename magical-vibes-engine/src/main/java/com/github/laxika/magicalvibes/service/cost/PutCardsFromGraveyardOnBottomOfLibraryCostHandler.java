package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CountWords;
import com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Pays one payment of {@link PutCardsFromGraveyardOnBottomOfLibraryCost}: {@code count} cards of the payer's graveyard
 * (or of any one graveyard, for the single-graveyard form) put on the bottom of their owners' libraries as one
 * graveyard-leave batch. The single-graveyard form's several payments (one per age counter, CR 702.24a) are its
 * caller's to ask for; {@link #canPay} answers whether every one of them could be made.
 */
@Component
public class PutCardsFromGraveyardOnBottomOfLibraryCostHandler
        implements CostHandler<PutCardsFromGraveyardOnBottomOfLibraryCost> {

    private final GraveyardCardPaymentSupport support;

    public PutCardsFromGraveyardOnBottomOfLibraryCostHandler(GraveyardCardPaymentSupport support) {
        this.support = support;
    }

    @Override
    public Class<PutCardsFromGraveyardOnBottomOfLibraryCost> costType() {
        return PutCardsFromGraveyardOnBottomOfLibraryCost.class;
    }

    @Override
    public boolean canPay(CostContext context, PutCardsFromGraveyardOnBottomOfLibraryCost cost, int xValue) {
        if (!cost.fromSingleGraveyard()) {
            return support.graveyardCards(context, context.payerId(), null).size() >= cost.count();
        }
        int payments = 0;
        for (UUID ownerId : context.gameData().orderedPlayerIds) {
            payments += support.graveyardCards(context, ownerId, null).size() / cost.count();
        }
        return payments >= cost.payments();
    }

    @Override
    public CostObjects candidates(CostContext context, PutCardsFromGraveyardOnBottomOfLibraryCost cost, int xValue) {
        if (!cost.fromSingleGraveyard()) {
            return CostObjects.graveyardCards(support.graveyardCards(context, context.payerId(), null));
        }
        List<Card> cards = new ArrayList<>();
        for (UUID ownerId : context.gameData().orderedPlayerIds) {
            List<Card> graveyard = support.graveyardCards(context, ownerId, null);
            if (graveyard.size() >= cost.count()) {
                cards.addAll(graveyard);
            }
        }
        return CostObjects.graveyardCards(cards);
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, PutCardsFromGraveyardOnBottomOfLibraryCost cost,
                                           int xValue) {
        String cards = cost.count() == 1 ? "a card" : CountWords.of(cost.count()) + " cards";
        return Optional.of(CostQuestion.exactly(cost.count(), candidates(context, cost, xValue), cards,
                cost.fromSingleGraveyard() ? "from a single graveyard to put on the bottom of their owner's library"
                        : "from your graveyard to put on the bottom of your library"));
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, PutCardsFromGraveyardOnBottomOfLibraryCost cost,
                                        int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain("Not enough cards in graveyard to pay the library cost (need "
                + cost.count() + ")"));
    }

    @Override
    public Optional<GameText> check(CostContext context, PutCardsFromGraveyardOnBottomOfLibraryCost cost, int xValue,
                                    CostObjects objects) {
        List<Card> cards = objects.graveyardCards();
        Set<Card> distinct = Collections.newSetFromMap(new IdentityHashMap<>());
        distinct.addAll(cards);
        Set<Card> candidates = Collections.newSetFromMap(new IdentityHashMap<>());
        candidates.addAll(candidates(context, cost, xValue).graveyardCards());
        String from = cost.fromSingleGraveyard() ? "a single graveyard" : "your graveyard";
        if (cards.size() != cost.count() || distinct.size() != cards.size() || !candidates.containsAll(distinct)) {
            return Optional.of(GameText.plain("Must choose exactly " + cost.count() + " cards from " + from));
        }
        if (cards.stream().map(card -> GraveyardCardPaymentSupport.graveyardOwnerOf(context.gameData(), card)).distinct().count() > 1) {
            return Optional.of(GameText.plain("The cards chosen must come from a single graveyard"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, PutCardsFromGraveyardOnBottomOfLibraryCost cost, int xValue,
                        CostObjects objects) {
        return PaidCost.ofCards(support.putOnBottomOfLibrary(context, objects.graveyardCards()));
    }

}
