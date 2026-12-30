package com.github.laxika.magicalvibes.model.effect;

/**
 * "You may play {@code amount} additional land(s) on each of your turns."
 * Static ability on the permanent — while on the battlefield it raises only its controller's
 * per-turn land-play allowance by {@code amount} (counted in {@code LandPlayPermissionService.getMaxLandsThisTurn}),
 * unlike the symmetric {@link EachPlayerPlaysAdditionalLandEffect}. Added as a
 * static ability, used by The Gitrog Monster (1) and Azusa, Lost but Seeking (2).
 * {@link PlayAdditionalLandsEffect} floats it on a player for one turn.
 *
 * @param amount how many extra land plays the controller gains each of their turns
 */
public record PlaysAdditionalLandEachTurnEffect(int amount) implements CardEffect {
}
