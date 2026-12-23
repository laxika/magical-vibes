package com.github.laxika.magicalvibes.networking.message;

import java.util.UUID;

/**
 * A request to begin casting a card with nothing announced but the card, where it is cast from and the way it is cast:
 * the engine then asks its caster each choice the cast announces, in rule order, through the interaction prompts
 * ({@link InteractionPromptMessage#cast()}), offering only legal answers (CR 601.2b-601.2h). The way is named up front
 * because an earlier choice such as a flashback or an alternative cost restricts the later announcements (CR 601.2b).
 * A cast in progress is given up with a {@link CancelCastRequest}.
 *
 * <p>The fields mean what they mean in a {@link PlayCardRequest}: {@code cardIndex} the card's place in its zone (the
 * hand, or a graveyard without the card cast), {@code handOwnerId} another player's hand it is cast from (Sen
 * Triplets), {@code fromGraveyard}, {@code fromExileCardId}, {@code fromLibraryTop} with {@code libraryOwnerId} and
 * {@code commandCardId} the zone it is cast from, {@code alternativeCostId} which of its alternative costs it pays
 * ({@code AlternativeCostView.id}), {@code castPermissionId} which permission a graveyard cast uses
 * ({@code CastPermissionView.id}), {@code flashback} a cast from a graveyard through a permission, {@code adventure}
 * a cast as its Adventure (CR 716.3), {@code grantedAdventure} the Adventure a static effect grants it rather than its
 * printed one, {@code alternateCost} a cast forced onto the alternative cost no other field names, and
 * {@code prototyped} a cast prototyped, or, when {@code false}, one with the card's normal characteristics (CR 719.3).
 */
public record BeginCastRequest(int cardIndex, UUID handOwnerId, Boolean fromGraveyard, UUID fromExileCardId,
                               Boolean fromLibraryTop, UUID libraryOwnerId, UUID commandCardId,
                               String alternativeCostId, String castPermissionId, Boolean flashback,
                               Boolean adventure, Boolean grantedAdventure, Boolean alternateCost,
                               Boolean prototyped) {

    /** A request to begin casting the card at {@code cardIndex} of the caster's own hand, nothing else named. */
    public static BeginCastRequest fromHand(int cardIndex) {
        return new BeginCastRequest(cardIndex, null, null, null, null, null, null, null, null, null, null, null, null,
                null);
    }

    /**
     * The {@link PlayCardRequest} naming the same card, zone and way, with no choice the cast announces: the cast the
     * engine makes stepwise.
     */
    public PlayCardRequest toPlayCardRequest() {
        return PlayCardRequest.forCard(cardIndex).handOwnerId(handOwnerId).fromGraveyard(fromGraveyard)
                .fromExileCardId(fromExileCardId).fromLibraryTop(fromLibraryTop).libraryOwnerId(libraryOwnerId)
                .commandCardId(commandCardId).alternativeCostId(alternativeCostId).castPermissionId(castPermissionId)
                .flashback(flashback).adventure(adventure).grantedAdventure(grantedAdventure)
                .alternateCost(alternateCost).prototyped(prototyped).build();
    }
}
