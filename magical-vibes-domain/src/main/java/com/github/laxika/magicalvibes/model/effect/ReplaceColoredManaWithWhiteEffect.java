package com.github.laxika.magicalvibes.model.effect;

/**
 * "Spells and abilities you control that would add colored mana instead add that much white mana." No permanent prints
 * it: a resolution floats it on a player ({@link GrantStaticEffectToPlayerEffect}, "until end of turn": False Dawn),
 * and only floated copies are read.
 */
public record ReplaceColoredManaWithWhiteEffect() implements CardEffect {
}
