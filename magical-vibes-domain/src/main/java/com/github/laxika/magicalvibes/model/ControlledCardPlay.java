package com.github.laxika.magicalvibes.model;

import java.util.UUID;

/**
 * The play of a card Word of Command makes a player it controls: "You control that player until this spell finishes
 * resolving. The player plays that card if able. ... If the chosen card is cast as a spell, you control the player while
 * that spell is resolving."
 *
 * @param controllerId the player who controls the other
 * @param controlledId the player who plays the card
 * @param cardId       the card, or {@code null} until it is chosen
 * @param phase        how far the play has come
 * @param waiting      Word of Command, which goes on when the play is over, or {@code null} until the card is chosen
 * @param waitingIndex the index of the effect Word of Command goes on from
 */
public record ControlledCardPlay(UUID controllerId, UUID controlledId, UUID cardId, Phase phase, StackEntry waiting,
                                 int waitingIndex) {

    /** How far the play has come. */
    public enum Phase {
        /** The card is being chosen from the controlled player's hand. */
        CHOOSING,
        /** The controlled player is playing the card. */
        PLAYING,
        /** The card has been cast; it is on the stack or resolving. */
        CAST,
        /** The card wasn't cast: it was played as a land, or stays in the hand. */
        ENDED
    }

    /** {@code controllerId} chooses the card {@code controlledId} plays. */
    public static ControlledCardPlay choosing(UUID controllerId, UUID controlledId) {
        return new ControlledCardPlay(controllerId, controlledId, null, Phase.CHOOSING, null, 0);
    }

    /** The play of the chosen {@code card}, behind which {@code waiting} waits to go on from {@code waitingIndex}. */
    public ControlledCardPlay playing(Card card, StackEntry waiting, int waitingIndex) {
        return new ControlledCardPlay(controllerId, controlledId, card.getId(), Phase.PLAYING, waiting, waitingIndex);
    }

    /** This play once it has come to {@code phase}. */
    public ControlledCardPlay in(Phase phase) {
        return new ControlledCardPlay(controllerId, controlledId, cardId, phase, waiting, waitingIndex);
    }

    /** Whether {@code card} was cast as this play says and hasn't finished resolving yet. */
    public boolean isCastAs(Card card) {
        return phase == Phase.CAST && isOf(card);
    }

    /** Whether {@code card} is the chosen one. */
    public boolean isOf(Card card) {
        return card != null && card.getId().equals(cardId);
    }
}
