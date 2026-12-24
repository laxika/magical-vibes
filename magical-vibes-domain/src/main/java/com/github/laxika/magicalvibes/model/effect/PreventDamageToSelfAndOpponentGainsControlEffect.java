package com.github.laxika.magicalvibes.model.effect;

/**
 * "If damage would be dealt to this creature, prevent that damage and an opponent gains control of it" (Khârn the
 * Betrayer). The control change happens for damage that can't be prevented too (CR 615.12).
 */
public record PreventDamageToSelfAndOpponentGainsControlEffect() implements CardEffect {
}
