package com.github.laxika.magicalvibes.model;

import java.util.List;

/**
 * An immutable, resolved deck. Card instances are owned and frozen when the game starts.
 *
 * @param commanders the cards designated as the deck's commander, which aren't in {@code mainDeck}: none outside
 *                   Commander, one there, or two under a partner ability (CR 702.124a)
 */
public record DeckDefinition(List<Card> mainDeck, List<Card> sideboard, List<Card> commanders) {
    public DeckDefinition {
        mainDeck = List.copyOf(mainDeck);
        sideboard = List.copyOf(sideboard);
        commanders = List.copyOf(commanders);
    }
}
