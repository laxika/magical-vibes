package com.github.laxika.magicalvibes.model.effect;

/**
 * "Creatures dealt damage by this creature this turn can't be regenerated this turn." {@code GraveyardService} refuses
 * to regenerate a creature the turn's damage history ({@code DamageHistory.creatureCardsDamaged}) says the creature
 * this applies to dealt damage to, before the effect began as well. Bone Shaman gains it as an ability
 * ({@link GrantEffectToTargetEffect}), gone with the creature or its abilities (CR 613.1f); floated on a permanent as a rule
 * ({@link ApplyRuleToPermanentEffect}, Runesword) it keeps applying after that permanent leaves the battlefield.
 */
public record CreaturesDamagedBySourceCantBeRegeneratedEffect() implements CardEffect {
}
