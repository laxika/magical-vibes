package com.github.laxika.magicalvibes.model;

/**
 * A pick of a card to discard that waits for whether the card goes on top of its owner's library instead of into their
 * graveyard (Library of Leng), and is then made again with the answer.
 *
 * @param choice    the discard the card was picked for
 * @param cardIndex the picked card's index in the hand
 * @param onLibrary the answer, or {@code null} until it is given
 */
public record DiscardToLibraryChoice(PendingInteraction.DiscardChoice choice, int cardIndex, Boolean onLibrary) {
}
