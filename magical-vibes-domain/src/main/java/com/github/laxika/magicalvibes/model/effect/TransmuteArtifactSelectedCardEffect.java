package com.github.laxika.magicalvibes.model.effect;

/**
 * Continues Transmute Artifact after its library card has been selected.
 *
 * @param sacrificedManaValue the sacrificed artifact's mana value as it last existed on the battlefield, read from the
 *                            spell's sacrifice step as the search began
 */
public record TransmuteArtifactSelectedCardEffect(int sacrificedManaValue) implements CardEffect {
}
