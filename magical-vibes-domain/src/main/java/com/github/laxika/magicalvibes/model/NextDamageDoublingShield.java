package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;

import java.util.UUID;

/**
 * "The next time that source would deal damage this turn, it deals double that damage instead", in force.
 *
 * @param sourceId   the permanent, spell or other object that deals the damage
 * @param combatOnly whether only its next combat damage is doubled
 */
public record NextDamageDoublingShield(UUID sourceId, boolean combatOnly) implements CardEffect {
}
