package com.github.laxika.magicalvibes.model.effect;

/**
 * STATIC replacement effect for a player aura: if a card would be put into the enchanted player's
 * graveyard from anywhere, instead that card is revealed and put on the bottom of that player's
 * library (Wheel of Sun and Moon). Tokens aren't cards, so it
 * doesn't apply to them.
 */
public record RevealAndPutOnBottomOfLibraryInsteadOfGraveyardEffect() implements PermanentMoveReplacementEffect {
}
