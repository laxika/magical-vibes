package com.github.laxika.magicalvibes.model.effect;

/**
 * Replacement effect: "If a creature dealt damage by this creature this turn would die, exile it
 * instead." It may be a printed static effect or an effect granted to a targeted permanent until
 * end of turn.
 *
 * <p>Only replaces a creature moving from the battlefield to a graveyard (dying), and only for
 * creatures the turn's damage history ({@code DamageHistory.creatureCardsDamaged}) says this permanent
 * dealt damage to. Because the creature never reaches a graveyard, its dies-triggers do not fire.
 * Applied in {@code PermanentRemovalService}, which is the one place that knows the dying permanent
 * was a creature. On a creature this is "dealt damage by this creature"; on an Aura it is "dealt
 * damage by enchanted creature" (the Aura stays attached to the damaging permanent). The
 * replacement stops applying if the damaging permanent — or the Aura granting the ability — has
 * left the battlefield by the time the damaged creature dies. Used by Frostwielder and Kumano's
 * Blessing.
 */
public record ExileCreaturesDamagedBySourceInsteadOfDyingEffect() implements CardEffect {
}
