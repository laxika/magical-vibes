package com.github.laxika.magicalvibes.model.action;

import java.util.UUID;

import com.github.laxika.magicalvibes.model.Card;

/**
 * The return of a card exiled "until" something happens (CR 610.3): until its source leaves the battlefield
 * ({@code GameData.exileReturnOnPermanentLeave}) or until an opponent becomes the monarch
 * ({@code GameData.exileReturnOnOpponentBecomesMonarch}). The card returns to the battlefield under
 * {@code controllerId}'s control ({@code returnTapped}: tapped), to that player's hand ({@code returnToHand}) or to
 * their graveyard ({@code returnToGraveyard}).
 */
public record PendingExileReturn(
        Card card,
        UUID controllerId,
        boolean returnTapped,
        boolean returnToHand,
        boolean returnToGraveyard) {

    public PendingExileReturn(Card card, UUID controllerId, boolean returnTapped, boolean returnToHand) {
        this(card, controllerId, returnTapped, returnToHand, false);
    }

    public PendingExileReturn(Card card, UUID controllerId) {
        this(card, controllerId, false, false);
    }

    public PendingExileReturn(Card card, UUID controllerId, boolean returnTapped) {
        this(card, controllerId, returnTapped, false);
    }

    public static PendingExileReturn toGraveyard(Card card, UUID ownerId) {
        return new PendingExileReturn(card, ownerId, false, false, true);
    }
}
