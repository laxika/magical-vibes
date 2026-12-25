package com.github.laxika.magicalvibes.model.effect;

/**
 * "Damage that would be dealt to that creature this turn can't be prevented or dealt instead to another permanent or
 * player" (Whippoorwill). No permanent prints it: a resolution floats it on a permanent
 * ({@link ApplyRuleToPermanentEffect}), and only floated copies are read
 * ({@code GameData.damageCantBePreventedOrRedirected}).
 */
public record DamageToThisCantBePreventedOrRedirectedEffect() implements CardEffect {
}
