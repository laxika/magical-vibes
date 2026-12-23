package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;

import java.util.List;

/**
 * One-shot, non-targeting effect with no duration (CR 611.2a): the source becomes exactly the named creature types
 * ("becomes a Kithkin Spirit") and, when supplied, has the given base power and toughness. The new creature types
 * replace every creature type it had, whatever gave it them (CR 205.1a). The types are floating layer 4 effects and
 * the base power and toughness a floating sublayer 7b effect, so later effects of either kind apply over them
 * (CR 613.7).
 *
 * <p>When {@code requiredSubtype} is non-null the effect only applies if the source has that subtype as it resolves:
 * "If this creature is a Spirit, it becomes a Kithkin Spirit Warrior with base power and toughness 4/4" (Figure of
 * Destiny). For "in addition to its other types" use {@link GrantSubtypeEffect}.
 *
 * @param power           the base power to set on the source, or {@code null} to leave it unchanged
 * @param toughness       the base toughness to set on the source, or {@code null} to leave it unchanged
 * @param requiredSubtype if non-null, the effect only applies when the source has this subtype
 * @param creatureTypes   the exact creature types the source becomes
 * @param grantsProtectionFromOpponents whether to also grant protection from the ability controller's opponents
 */
public record BecomeCreatureTypeWithBasePowerToughnessEffect(Integer power, Integer toughness,
                                                             CardSubtype requiredSubtype,
                                                             List<CardSubtype> creatureTypes,
                                                             boolean grantsProtectionFromOpponents)
        implements CardEffect {

    public BecomeCreatureTypeWithBasePowerToughnessEffect {
        creatureTypes = List.copyOf(creatureTypes);
    }

    /**
     * Sets the source's creature types to exactly {@code creatureTypes}, optionally setting base power and toughness,
     * when it currently has {@code requiredSubtype} ({@code null} for an unconditional change).
     */
    public static BecomeCreatureTypeWithBasePowerToughnessEffect settingCreatureTypes(
            Integer power, Integer toughness, CardSubtype requiredSubtype, CardSubtype... creatureTypes) {
        return new BecomeCreatureTypeWithBasePowerToughnessEffect(power, toughness, requiredSubtype,
                List.of(creatureTypes), false);
    }

    /** This effect, also granting the source protection from each of the ability controller's opponents. */
    public BecomeCreatureTypeWithBasePowerToughnessEffect withProtectionFromOpponents() {
        return new BecomeCreatureTypeWithBasePowerToughnessEffect(power, toughness, requiredSubtype, creatureTypes,
                true);
    }

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.NONE;
    }
}
