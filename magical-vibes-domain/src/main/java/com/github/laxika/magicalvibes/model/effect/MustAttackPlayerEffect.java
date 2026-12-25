package com.github.laxika.magicalvibes.model.effect;

/**
 * "[This creature] attacks a player each combat if able" (Nahiri, the Unforgiving), floated on the creature by a
 * resolution ({@link ApplyRuleToPermanentEffect}): obeyed by attacking any player, not a planeswalker or battle
 * (CR 508.1d). A rule about the creature, not an ability of it.
 */
public record MustAttackPlayerEffect() implements CardEffect {
}
