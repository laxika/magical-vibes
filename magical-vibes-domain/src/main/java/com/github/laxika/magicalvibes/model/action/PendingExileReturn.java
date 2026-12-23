package com.github.laxika.magicalvibes.model.action;

import java.util.List;
import java.util.UUID;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;

/**
 * The return of a card exiled "until" something happens (CR 610.3): until its source leaves the battlefield
 * ({@code GameData.exileReturnOnPermanentLeave}) or until an opponent becomes the monarch
 * ({@code GameData.exileReturnOnOpponentBecomesMonarch}), or by the source's separate "when this leaves the
 * battlefield, return the exiled card" ability. The card returns to the battlefield under {@code controllerId}'s
 * control ({@code returnTapped}: tapped), to that player's hand ({@code returnToHand}) or to their graveyard
 * ({@code returnToGraveyard}).
 *
 * @param throughLeavesAbility whether a leaves-the-battlefield triggered ability of the source returns the card, linked
 *                             to the ability that exiled it (CR 607.2a): it returns only if the source has that ability
 *                             as it leaves (CR 603.10a). {@code false} for an "until" duration, which returns it
 *                             whatever the source has become
 * @param exileEntryVersion    the exile stay the return is about, recorded as it is registered: a card that left that
 *                             stay is a new object it doesn't return (CR 400.7)
 * @param copyScopeId          the copy effect that supplied the source's exiling ability, {@code null} for none,
 *                             recorded as it is registered: only the linked leaves-the-battlefield ability of the same
 *                             copy effect returns the card (CR 707.7)
 * @param returnedBy           the player whose effect exiled the card and so returns it as the duration ends (CR 610.3),
 *                             recorded as it is registered: they put it onto the battlefield, whoever it enters under
 */
public record PendingExileReturn(
        Card card,
        UUID controllerId,
        boolean returnTapped,
        boolean returnToHand,
        boolean returnToGraveyard,
        boolean throughLeavesAbility,
        long exileEntryVersion,
        UUID copyScopeId,
        UUID returnedBy) {

    public PendingExileReturn(Card card, UUID controllerId, boolean returnTapped, boolean returnToHand) {
        this(card, controllerId, returnTapped, returnToHand, false, false, 0L, null, null);
    }

    public PendingExileReturn(Card card, UUID controllerId) {
        this(card, controllerId, false, false);
    }

    public PendingExileReturn(Card card, UUID controllerId, boolean returnTapped) {
        this(card, controllerId, returnTapped, false);
    }

    /**
     * The returns of the cards an exiled permanent left the battlefield as ({@code Permanent.cardsLeavingBattlefield()},
     * read before it left): both cards of a melded permanent (CR 713.8c) and every component of a merged one
     * (CR 731.3c) return, and a token, which ceased to exist, doesn't (CR 111.7).
     */
    public static List<PendingExileReturn> ofEach(List<Card> leavingCards, UUID controllerId) {
        return leavingCards.stream().filter(card -> !card.isToken())
                .map(card -> new PendingExileReturn(card, controllerId)).toList();
    }

    /** This return putting the card onto the battlefield tapped when {@code value} is set. */
    public PendingExileReturn tapped(boolean value) {
        return new PendingExileReturn(card, controllerId, value, returnToHand, returnToGraveyard,
                throughLeavesAbility, exileEntryVersion, copyScopeId, returnedBy);
    }

    public static PendingExileReturn toGraveyard(Card card, UUID ownerId) {
        return new PendingExileReturn(card, ownerId, false, false, true, false, 0L, null, null);
    }

    /** This return made by the source's separate leaves-the-battlefield ability when {@code value} is set. */
    public PendingExileReturn throughLeavesAbility(boolean value) {
        return new PendingExileReturn(card, controllerId, returnTapped, returnToHand, returnToGraveyard, value,
                exileEntryVersion, copyScopeId, returnedBy);
    }

    /**
     * This return about the exile stay {@code version}, exiled by an ability of the copy effect {@code scopeId} that
     * {@code exilingPlayerId} controlled.
     */
    public PendingExileReturn boundTo(long version, UUID scopeId, UUID exilingPlayerId) {
        return new PendingExileReturn(card, controllerId, returnTapped, returnToHand, returnToGraveyard,
                throughLeavesAbility, version, scopeId, exilingPlayerId);
    }

    /** Whether the card is still in the exile stay this return is about (CR 400.7). */
    public boolean isStillExiled(GameData gameData) {
        return gameData.isInExileStay(card.getId(), exileEntryVersion);
    }
}
