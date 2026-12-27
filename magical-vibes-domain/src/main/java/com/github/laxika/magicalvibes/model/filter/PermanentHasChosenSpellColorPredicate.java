package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches permanents carrying the color chosen by the currently resolving spell or ability. After "each player
 * chooses a color" ({@code ChooseColorAtResolutionEffect.each}), {@link #chosenByItsController()} matches a permanent
 * of the color its controller chose ("the color its controller chose", Selective Obliteration).
 *
 * @param byItsController whether the color is the one the permanent's controller chose
 */
public record PermanentHasChosenSpellColorPredicate(boolean byItsController)
        implements PermanentCharacteristicPredicate {

    /** "Of the chosen color". */
    public PermanentHasChosenSpellColorPredicate() {
        this(false);
    }

    /** "Of the color its controller chose", after each player chose one. */
    public static PermanentHasChosenSpellColorPredicate chosenByItsController() {
        return new PermanentHasChosenSpellColorPredicate(true);
    }
}
