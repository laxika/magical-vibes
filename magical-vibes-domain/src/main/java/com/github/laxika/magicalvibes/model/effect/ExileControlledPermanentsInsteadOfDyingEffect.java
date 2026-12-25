package com.github.laxika.magicalvibes.model.effect;

/**
 * "If a permanent you control would be put into a graveyard from the battlefield, exile it instead. Return it to the
 * battlefield under its owner's control at the beginning of the next end step." No permanent prints it: a resolution
 * floats it on a player ({@link GrantStaticEffectToPlayerEffect}, Cosmic Intervention), and only floated copies are
 * read.
 */
public record ExileControlledPermanentsInsteadOfDyingEffect() implements CardEffect {
}
