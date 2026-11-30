package com.github.laxika.magicalvibes.model.effect;

/**
 * Static as-enters ability (CR 614.1c) to indicate that the controller chooses a creature
 * on the battlefield — any creature, regardless of controller — as this permanent enters
 * ("As this Aura enters, choose a creature."). The entering permanent keeps the chosen creature as its
 * {@code LinkedChoice.CHOSEN_PERMANENT}.
 *
 * <p>Unlike {@link ChoosePermanentOnEnterEffect} the choice is not restricted to other
 * creatures the controller controls, and it is supported for Auras (which are not creatures
 * themselves), not just entering creatures. Used by Metamorphic Alteration.
 */
public record ChooseCreatureOnEnterEffect() implements CardEffect {
}
