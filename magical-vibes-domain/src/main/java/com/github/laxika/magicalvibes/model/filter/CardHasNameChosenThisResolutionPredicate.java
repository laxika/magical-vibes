package com.github.laxika.magicalvibes.model.filter;

/**
 * "A card with the chosen name" in the steps after a "choose a card name" step of the same resolution: one of the
 * card's names is the chosen one (CR 709.4a). Matches nothing when none was chosen.
 *
 * @param chosenByItsOwner "the card a player revealed has the name they chose": the name the card's owner chose in
 *                         the resolution's {@code StepKind.NAME} step, where each of several players chose one
 *                         (CR 400.3: a card in a library, hand or graveyard is its owner's); matches nothing when its
 *                         owner chose none
 */
public record CardHasNameChosenThisResolutionPredicate(boolean chosenByItsOwner) implements CardPredicate {

    /** The name chosen most recently in the resolution. */
    public CardHasNameChosenThisResolutionPredicate() {
        this(false);
    }

    /** The name the card's own owner chose ({@link #chosenByItsOwner}). */
    public static CardHasNameChosenThisResolutionPredicate byItsOwner() {
        return new CardHasNameChosenThisResolutionPredicate(true);
    }
}
