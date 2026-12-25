package com.github.laxika.magicalvibes.model.effect;


/**
 * "You may tap lands you don't control for mana. Spend this mana only to cast spells." No permanent prints it: a
 * resolution floats it on a player ({@link GrantStaticEffectToPlayerEffect}, "until end of turn": Piracy), and only
 * floated copies are read. The foreign-land tap action gives the mana the {@link ManaRestriction.Spells} restriction.
 */
public record MayTapLandsYouDontControlForSpellsEffect() implements CardEffect {
}
