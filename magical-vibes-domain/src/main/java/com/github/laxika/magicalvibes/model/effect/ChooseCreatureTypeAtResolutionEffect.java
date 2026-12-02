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
 * @param choosers who chooses one each; {@code null} for the controller alone
 */
public record ChooseCreatureTypeAtResolutionEffect(PlayerSubject choosers) implements CardEffect {

    public ChooseCreatureTypeAtResolutionEffect {
        if (choosers != null && choosers.declaresTarget()) {
            throw new IllegalArgumentException("Who chooses is no target of this step: " + choosers);
        }
    }

    /** The controller's choice. */
    public ChooseCreatureTypeAtResolutionEffect() {
        this(null);
    }

    /** "Each player chooses a creature type": one choice for each player {@code choosers} names, in APNAP order. */
    public static ChooseCreatureTypeAtResolutionEffect each(PlayerSubject choosers) {
        return new ChooseCreatureTypeAtResolutionEffect(Objects.requireNonNull(choosers, "choosers"));
    }
}
