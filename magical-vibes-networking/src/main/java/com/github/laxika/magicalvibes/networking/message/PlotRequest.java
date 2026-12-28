package com.github.laxika.magicalvibes.networking.message;

/**
 * Plots a card, a special action (CR 116.2k): the one at {@code cardIndex} of the acting player's hand, or the top card
 * of their library when {@code fromLibraryTop} is set, which leaves {@code cardIndex} unread.
 */
public record PlotRequest(int cardIndex, boolean fromLibraryTop) {
}
