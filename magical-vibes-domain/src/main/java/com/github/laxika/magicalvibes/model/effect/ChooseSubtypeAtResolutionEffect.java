package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import java.util.Objects;
import java.util.Set;

/**
 * "Choose a creature type", "choose a land type" as a step: the controller chooses as the effect resolves (CR 608.2d)
 * and the resolution keeps the subtype, read by {@code PermanentHasTypeChosenThisResolutionPredicate} and
 * {@code CardHasTypeChosenThisResolutionPredicate} in the steps after it.
 *
 * <p>"Each player chooses a creature type" is {@link #each}: each player {@code choosers} names chooses one, in APNAP
 * order (CR 101.4), and the resolution keeps every answer by its chooser. "A type chosen this way" then matches any of
 * them ("destroy all creatures that aren't of a type chosen this way", Harsh Mercy).
 *
 * <p>"Choose a land type" is {@link #landType()}: every land type, the nonbasic ones too (CR 205.3i), and "each land of
 * the chosen type" is a set narrowed by the same predicate (Vision Charm). "Choose a nonbasic land type" is
 * {@link #nonbasicLandType()} (March from Velis Vel).
 *
 * <p>"Choose a planeswalker type" is {@link #planeswalkerType()} (Leori, Sparktouched Hunter), and "choose a creature
 * type other than Wall" {@link #creatureTypeOtherThan}.
 *
 * @param choosers who chooses one each; {@code null} for the controller alone
 * @param offered  the kind of subtype offered
 * @param excluded the subtypes of that kind that can't be chosen
 */
public record ChooseSubtypeAtResolutionEffect(PlayerSubject choosers, Offered offered, Set<CardSubtype> excluded)
        implements CardEffect {

    /** The kind of subtype the step offers. */
    public enum Offered {
        /** "Choose a creature type". */
        CREATURE_TYPES,
        /** "Choose a land type": every land type, basic or not (CR 205.3i). */
        LAND_TYPES,
        /** "Choose a nonbasic land type": every land type but the basic ones (CR 205.3i). */
        NONBASIC_LAND_TYPES,
        /** "Choose a planeswalker type". */
        PLANESWALKER_TYPES
    }

    public ChooseSubtypeAtResolutionEffect {
        if (choosers != null && choosers.declaresTarget()) {
            throw new IllegalArgumentException("Who chooses is no target of this step: " + choosers);
        }
        Objects.requireNonNull(offered, "offered");
        excluded = Set.copyOf(excluded);
        if (!excluded.isEmpty() && offered != Offered.CREATURE_TYPES) {
            throw new IllegalArgumentException("Only a creature type is chosen other than some: " + offered);
        }
    }

    private ChooseSubtypeAtResolutionEffect(PlayerSubject choosers, Offered offered) {
        this(choosers, offered, Set.of());
    }

    /** This step for {@code chooser} alone. */
    public ChooseSubtypeAtResolutionEffect chosenBy(PlayerSubject chooser) {
        return new ChooseSubtypeAtResolutionEffect(chooser, offered, excluded);
    }

    /** "Choose a creature type other than Wall": the controller chooses one that isn't {@code excluded}. */
    public static ChooseSubtypeAtResolutionEffect creatureTypeOtherThan(CardSubtype... excluded) {
        return new ChooseSubtypeAtResolutionEffect(null, Offered.CREATURE_TYPES, Set.of(excluded));
    }

    /** "Choose a planeswalker type": the controller chooses one. */
    public static ChooseSubtypeAtResolutionEffect planeswalkerType() {
        return new ChooseSubtypeAtResolutionEffect(null, Offered.PLANESWALKER_TYPES);
    }

    /** "Choose a creature type": the controller chooses one. */
    public static ChooseSubtypeAtResolutionEffect creatureType() {
        return new ChooseSubtypeAtResolutionEffect(null, Offered.CREATURE_TYPES);
    }

    /** "Each player chooses a creature type": one choice for each player {@code choosers} names, in APNAP order. */
    public static ChooseSubtypeAtResolutionEffect each(PlayerSubject choosers) {
        return new ChooseSubtypeAtResolutionEffect(Objects.requireNonNull(choosers, "choosers"), Offered.CREATURE_TYPES);
    }

    /** "Choose a land type": the controller chooses any land type, basic or nonbasic. */
    public static ChooseSubtypeAtResolutionEffect landType() {
        return new ChooseSubtypeAtResolutionEffect(null, Offered.LAND_TYPES);
    }

    /** "Choose a nonbasic land type": the controller chooses a land type that isn't a basic one. */
    public static ChooseSubtypeAtResolutionEffect nonbasicLandType() {
        return new ChooseSubtypeAtResolutionEffect(null, Offered.NONBASIC_LAND_TYPES);
    }
}
