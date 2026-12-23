package com.github.laxika.magicalvibes.model.effect;

/**
 * Static effect: lands controlled by the source's controller gain the source's chosen basic land
 * type in addition to their other types (CR 305.7), and so its intrinsic mana ability (CR 305.6).
 *
 * <p>The chosen type is read from the source permanent's {@code chosenSubtype} field. The type
 * is added in layer 4; the mana ability comes with the type, so the land keeps its other abilities.
 */
public record GrantChosenBasicLandTypeToOwnLandsEffect() implements CardEffect {
}
