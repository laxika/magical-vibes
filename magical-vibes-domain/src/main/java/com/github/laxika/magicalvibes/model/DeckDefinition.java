package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * An immutable, resolved deck. Card instances are owned and frozen when the game starts.
 *
 * @param commanders the cards designated as the deck's commander, which aren't in {@code mainDeck}: none outside
 *                   Commander, one there, or two under a partner ability (CR 702.124a)
 * @param commanderColors the color chosen for a commander that {@linkplain Card#choosesColorAsCommander() has such a
 *                   choice} (CR 903.4b), by its card id; a commander with no color chosen yet isn't in it
 */
public record DeckDefinition(List<Card> mainDeck, List<Card> sideboard, List<Card> commanders,
                             Map<UUID, CardColor> commanderColors) {
    public DeckDefinition(List<Card> mainDeck, List<Card> sideboard, List<Card> commanders) {
        this(mainDeck, sideboard, commanders, Map.of());
    }

    public DeckDefinition {
        mainDeck = List.copyOf(mainDeck);
        sideboard = List.copyOf(sideboard);
        commanders = List.copyOf(commanders);
        commanderColors = Map.copyOf(commanderColors);
    }
}
