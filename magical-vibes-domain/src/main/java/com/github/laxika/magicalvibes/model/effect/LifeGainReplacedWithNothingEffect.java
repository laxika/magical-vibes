package com.github.laxika.magicalvibes.model.effect;

/**
 * "If you would gain life, you gain no life instead" (CR 614.1a), unlike {@link PlayersCantGainLifeEffect}, with which
 * there is no gain to replace (CR 119.7). No permanent prints it: a resolution floats it on a player
 * ({@link GrantStaticEffectToPlayerEffect}, "this turn": Flames of the Blood Hand), and only floated copies are read.
 */
public record LifeGainReplacedWithNothingEffect() implements CardEffect {
}
