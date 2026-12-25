package com.github.laxika.magicalvibes.model.effect;

/**
 * "[This creature] can't be regenerated this turn": while it applies to a permanent, {@code GraveyardService} refuses
 * to regenerate it, whatever regeneration shields it has or gains later. No permanent prints it: a resolution floats it
 * on a permanent ({@link ApplyRuleToPermanentEffect}, Hurr Jackal; the rider "it can't be regenerated this turn" of a
 * damage effect), and only floated copies are read ({@code GameData.cantBeRegenerated}).
 */
public record CantBeRegeneratedEffect() implements CardEffect {
}
