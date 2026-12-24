package com.github.laxika.magicalvibes.model.effect;

/**
 * Mana Clash: "You and target opponent each flip a coin. Mana Clash deals 1 damage to each player
 * whose coin comes up tails. Repeat this process until both players' coins come up heads on the
 * same flip."
 *
 * <p>One round against the targeted opponent (the stack entry's {@code targetId}), the controller being the other
 * participant; its damage and the next round are added to the resolution as steps after it.
 */
public record ManaClashEffect() implements CardEffect {

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.benign(TargetPredicates.player());
    }
}
