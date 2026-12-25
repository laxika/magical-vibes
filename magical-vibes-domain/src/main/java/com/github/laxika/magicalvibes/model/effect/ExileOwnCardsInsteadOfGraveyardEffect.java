package com.github.laxika.magicalvibes.model.effect;

/**
 * "If a card would be put into your graveyard from anywhere, exile that card instead." Tokens are no cards. A
 * resolution floats it on a player ({@link GrantStaticEffectToPlayerEffect}, "this turn": Yawgmoth's Will), and only
 * floated copies are read; the static ability of a permanent is {@link GraveyardExileReplacementEffect}.
 */
public record ExileOwnCardsInsteadOfGraveyardEffect() implements CardEffect {
}
