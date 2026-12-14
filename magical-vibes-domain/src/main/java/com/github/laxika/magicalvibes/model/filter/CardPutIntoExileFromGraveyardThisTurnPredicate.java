package com.github.laxika.magicalvibes.model.filter;

/**
 * "A card in exile that was put there from a graveyard this turn": a non-token card in exile that moved there from a
 * graveyard this turn ({@code GameData.cardsExiledFromGraveyardThisTurn}, forgotten as it leaves exile, CR 400.7).
 * A card leaves only its owner's graveyard, so "from your graveyard" adds a card you own (Soovril, Patient
 * Antiquarian: {@code Subjects.targetExiledCard(..., PlayerRelation.SELF)}). Needs the game state.
 */
public record CardPutIntoExileFromGraveyardThisTurnPredicate() implements CardPredicate {
}
