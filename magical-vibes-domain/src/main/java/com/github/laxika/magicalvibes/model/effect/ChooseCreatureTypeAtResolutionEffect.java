package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "Choose a creature type" as a step: the controller chooses as the effect resolves (CR 608.2d) and the resolution
 * keeps the type, read by {@code PermanentHasTypeChosenThisResolutionPredicate} and
 * {@code CardHasTypeChosenThisResolutionPredicate} in the steps after it.
 *
 * <p>"Each player chooses a creature type" is {@link #each}: each player {@code choosers} names chooses one, in APNAP
 * order (CR 101.4), and the resolution keeps every answer by its chooser. "A type chosen this way" then matches any of
 * them ("destroy all creatures that aren't of a type chosen this way", Harsh Mercy).
 *
 * <p>"Choose a land type" is {@link #landType()}: the same step offering every land type, the nonbasic ones too
 * (CR 205.3i), and "each land of the chosen type" is a set narrowed by the same predicate (Vision Charm).
 *
 * @param choosers who chooses one each; {@code null} for the controller alone
 * @param offered  the kind of subtype offered: creature types, or land types
 */
public record ChooseCreatureTypeAtResolutionEffect(PlayerSubject choosers, Offered offered) implements CardEffect {

    /** The kind of subtype the step offers. */
    public enum Offered {
        /** "Choose a creature type". */
        CREATURE_TYPES,
        /** "Choose a land type": every land type, basic or not (CR 205.3i). */
        LAND_TYPES
    }

    public ChooseCreatureTypeAtResolutionEffect {
        if (choosers != null && choosers.declaresTarget()) {
            throw new IllegalArgumentException("Who chooses is no target of this step: " + choosers);
        }
        offered = offered == null ? Offered.CREATURE_TYPES : offered;
    }

    /** The choice of a creature type by {@code choosers}, one each ({@code null}: the controller alone). */
    public ChooseCreatureTypeAtResolutionEffect(PlayerSubject choosers) {
        this(choosers, Offered.CREATURE_TYPES);
    }

    /** The controller's choice. */
    public ChooseCreatureTypeAtResolutionEffect() {
        this(null);
    }

    /** "Each player chooses a creature type": one choice for each player {@code choosers} names, in APNAP order. */
    public static ChooseCreatureTypeAtResolutionEffect each(PlayerSubject choosers) {
        return new ChooseCreatureTypeAtResolutionEffect(Objects.requireNonNull(choosers, "choosers"));
    }

    /** "Choose a land type": the controller chooses any land type, basic or nonbasic. */
    public static ChooseCreatureTypeAtResolutionEffect landType() {
        return new ChooseCreatureTypeAtResolutionEffect(null, Offered.LAND_TYPES);
    }
}
