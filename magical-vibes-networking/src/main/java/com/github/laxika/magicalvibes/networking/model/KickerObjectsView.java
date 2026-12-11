package com.github.laxika.magicalvibes.networking.model;

/**
 * What a card's kicker names besides its mana (CR 601.2b, 702.33a), as the client asks for it when the card is kicked
 * from a graveyard, from exile or from the top of a library; the cast request sends the choices in its kicker fields.
 *
 * @param label              the cost as the prompt shows it, such as "Sacrifice a land"
 * @param permanentCount     the permanents it sacrifices, taps or returns
 * @param tapsPermanents     whether those permanents are tapped, so only untapped ones can pay
 * @param handCardCount      the hand cards it discards
 * @param graveyardCardCount the graveyard cards a forage exiles, unless a Food is sacrificed instead
 * @param forage             whether it forages: one Food or {@code graveyardCardCount} graveyard cards
 */
public record KickerObjectsView(String label, int permanentCount, boolean tapsPermanents, int handCardCount,
                                int graveyardCardCount, boolean forage) {
}
