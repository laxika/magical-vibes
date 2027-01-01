package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "Choose a color" as a step: the controller chooses as the effect resolves (CR 608.2d) and the resolution keeps the
 * color ({@code StackEntry.chosenColor()}) for the steps after it.
 *
 * <p>"Each player chooses a color" is {@link #each}: each player {@code choosers} names chooses one, in APNAP order
 * (CR 101.4), and the resolution keeps every answer by its chooser, read by
 * {@code PermanentHasChosenSpellColorPredicate.chosenByItsController()} ("unless it's only the color its controller
 * chose", Selective Obliteration).
 *
 * @param choosers who chooses one each; {@code null} for the controller alone
 */
public record ChooseColorAtResolutionEffect(PlayerSubject choosers) implements CardEffect {

    public ChooseColorAtResolutionEffect {
        if (choosers != null && choosers.declaresTarget()) {
            throw new IllegalArgumentException("Who chooses is no target of this step: " + choosers);
        }
    }

    /** The controller's choice. */
    public ChooseColorAtResolutionEffect() {
        this(null);
    }

    /** "Each player chooses a color": one choice for each player {@code choosers} names, in APNAP order. */
    public static ChooseColorAtResolutionEffect each(PlayerSubject choosers) {
        return new ChooseColorAtResolutionEffect(Objects.requireNonNull(choosers, "choosers"));
    }
}
