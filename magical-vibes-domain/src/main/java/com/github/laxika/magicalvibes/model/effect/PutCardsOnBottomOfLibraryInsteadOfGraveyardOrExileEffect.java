package com.github.laxika.magicalvibes.model.effect;

/**
 * "If a card would be put into your graveyard or exile from anywhere, put it on the bottom of your library instead."
 * No permanent prints it: a resolution floats it on a player ({@link GrantStaticEffectToPlayerEffect}, "this turn":
 * Yawgmoth's Testament), and only floated copies are read.
 */
public record PutCardsOnBottomOfLibraryInsteadOfGraveyardOrExileEffect() implements CardEffect {
}
