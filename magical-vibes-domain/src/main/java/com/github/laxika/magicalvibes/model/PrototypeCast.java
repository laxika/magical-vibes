package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/**
 * Prototype (CR 702.160a, 719.3): the card may be cast with {@code manaCost}, {@code color}, {@code power} and
 * {@code toughness} rather than its normal ones. That is a choice of the spell's characteristics, like a choice of face
 * ({@link SpellFace#PROTOTYPED}), and not an alternative cost: {@code manaCost} is then the spell's mana cost, which an
 * alternative cost may still be paid rather than.
 */
public record PrototypeCast(String manaCost, CardColor color, int power, int toughness) implements CastingOption {

    @Override
    public ManaCastingCost mana() {
        return new ManaCastingCost(manaCost);
    }

    @Override
    public List<CostEffect> costs() {
        return List.of();
    }

    /**
     * {@code card} with the characteristics it has as a prototyped spell, and as the permanent that spell becomes
     * (CR 719.3a, 719.3b): a mutable copy under its identity; {@code null} when it has no prototype.
     */
    public static Card prototypedCharacteristics(Card card) {
        PrototypeCast prototype = card.getCastingOption(PrototypeCast.class).orElse(null);
        if (prototype == null) {
            return null;
        }
        Card prototyped = card.createRuntimeCopy();
        prototyped.setManaCost(prototype.manaCost);
        prototyped.setColor(prototype.color);
        prototyped.setColors(List.of(prototype.color));
        prototyped.setPower(prototype.power);
        prototyped.setToughness(prototype.toughness);
        return prototyped;
    }
}
