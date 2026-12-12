package com.github.laxika.magicalvibes.model.amount;

/**
 * The number of times a non-token card was put into the targeted player's graveyard from their library
 * this turn, read from {@code GameData.cardsPutIntoGraveyardFromLibraryCountThisTurn}. Counts events, so a
 * card that later left the graveyard is still counted and a card put there again counts again (each is a
 * new object, CR 400.7). The target player's id comes from the stack entry's target channel. Used by
 * Cruel Calculations.
 */
public record CardsPutIntoGraveyardFromLibraryByTargetPlayerThisTurn() implements DynamicAmount {
}
