package com.github.laxika.magicalvibes.model.effect;

/**
 * A continuous static effect that may be a later part of a static ability whose earlier part is another effect of the
 * same card. An ability that says "this creature is a Dragon with base power and toughness 4/4, flying and '{R}: ...'"
 * is written as one effect for each part, and once its first part has applied to an object, the others keep applying to
 * that object even if the ability is removed meanwhile (CR 613.6).
 */
public interface SameAbilityPart extends CardEffect {

    /**
     * The layer 3 or 4 effect in the card's STATIC slot (possibly a {@link ConditionalEffect}) this effect is the later
     * part of, or {@code null} when it is an ability of its own.
     */
    CardEffect sameAbilityEarlierPart();
}
