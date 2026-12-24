package com.github.laxika.magicalvibes.model.trigger;

/**
 * Damage that would be dealt to you is prevented (CR 615.1), the damage prevented the ability's event value ("that
 * much"). Build it through {@link Triggers#damageToYouPrevented()}.
 */
public record DamagePreventedTrigger() implements Trigger {
}
