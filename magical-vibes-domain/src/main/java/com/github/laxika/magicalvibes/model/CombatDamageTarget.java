package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.Objects;
import java.util.UUID;

/**
 * One creature, player or planeswalker a combat damage assignment may put damage on.
 *
 * @param id                    the permanent's or player's id
 * @param name                  how it is named in the prompt: a reference to a permanent, so a face-down one is named
 *                              only to a player who may look at it, or a player's name
 * @param lethalDamageThreshold the damage that is lethal to it; 0 for a player or planeswalker
 * @param currentDamage         the damage already on it
 * @param isPlayer              whether it is a player or planeswalker rather than a creature
 */
public record CombatDamageTarget(UUID id, GameText name, int lethalDamageThreshold, int currentDamage,
                                 boolean isPlayer) {

    public CombatDamageTarget {
        Objects.requireNonNull(name);
    }
}
