package com.github.laxika.magicalvibes.model.action;

import java.util.UUID;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;

/**
 * The return of a card exiled "until" something happens (CR 610.3): until its source leaves the battlefield
 * ({@code GameData.exileReturnOnPermanentLeave}) or until an opponent becomes the monarch
 * ({@code GameData.exileReturnOnOpponentBecomesMonarch}). The card returns to the battlefield under
 * {@code controllerId}'s control, to that player's hand ({@code returnToHand}) or to their graveyard
 * ({@code returnToGraveyard}).
 */
public record PendingExileReturn(
        Card card,
        UUID controllerId,
        boolean returnTapped,
        boolean returnToHand,
        int plusOnePlusOneCounters,
        List<Card> additionalCards,
        boolean grantHaste,
        boolean returnToGraveyard,
        boolean plusOnePlusOneCountersOnlyOnCreatures,
        int loyaltyCountersOnPlaneswalkers,
        Set<UUID> cardsToAttachToPrimary,
        CounterType counterTypeOnReturn,
        int counterAmountOnReturn,
        Map<CounterType, Integer> countersOnReturn) {

    public PendingExileReturn {
        additionalCards = additionalCards == null ? List.of() : List.copyOf(additionalCards);
        cardsToAttachToPrimary = cardsToAttachToPrimary == null ? Set.of() : Set.copyOf(cardsToAttachToPrimary);
        countersOnReturn = countersOnReturn == null ? Map.of() : Map.copyOf(countersOnReturn);
    }

    public PendingExileReturn(Card card, UUID controllerId, boolean returnTapped, boolean returnToHand) {
        this(card, controllerId, returnTapped, returnToHand, 0, List.of(), false, false, false, 0, Set.of(), null, 0,
                Map.of());
    }

    public PendingExileReturn(Card card, UUID controllerId) {
        this(card, controllerId, false, false);
    }

    public PendingExileReturn(Card card, UUID controllerId, boolean returnTapped) {
        this(card, controllerId, returnTapped, false);
    }

    public static PendingExileReturn toGraveyard(Card card, UUID ownerId) {
        return new PendingExileReturn(card, ownerId, false, false, 0, List.of(), false, true, false, 0, Set.of(), null,
                0, Map.of());
    }
}
