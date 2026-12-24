package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Card;

import java.util.List;

/**
 * Engine-side abstraction over user-built (custom) decks, which are loaded from the application's
 * persistence layer. The engine itself only knows how to build {@code PrebuiltDeck}s; any module
 * that can resolve a custom deck id (e.g. the backend {@code DeckService}) provides an
 * implementation. {@link GameSetupService} consumes it optionally, so headless/AI/test contexts
 * that only use prebuilt decks need not supply one.
 */
public interface CustomDeckSource {

    default com.github.laxika.magicalvibes.model.DeckDefinition buildDefinition(String deckId) {
        return new com.github.laxika.magicalvibes.model.DeckDefinition(buildCustomDeck(deckId), buildCustomSideboard(deckId), List.of());
    }

    boolean isCustomDeck(String deckId);

    List<Card> buildCustomDeck(String deckId);

    /** Builds cards the player owns outside the game, such as a sideboard. */
    default List<Card> buildCustomSideboard(String deckId) {
        return List.of();
    }
}
