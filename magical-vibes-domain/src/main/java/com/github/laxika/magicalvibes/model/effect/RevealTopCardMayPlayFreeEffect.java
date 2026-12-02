package com.github.laxika.magicalvibes.model.effect;

import java.util.UUID;

/**
 * Reveals the top card of the controller's library. The controller may play that card
 * without paying its mana cost. When {@code libraryOwnerId} is non-null, that player's library
 * is used while the effect controller remains the player making the play-or-cast choice.
 *
 * <p>{@code notPlayedDestination} says where a card that isn't (or can't be) played goes:
 * {@link LookDestination#EXILE} exiles it (Djinn of Wishes), {@link LookDestination#TOP_OF_LIBRARY}
 * leaves it where it is (Leaf-Crowned Elder's Kinship reveal, where the card has already been
 * revealed), and {@link LookDestination#BOTTOM_OF_LIBRARY} bottoms it.</p>
 *
 * <p>A free cast of a revealed card that isn't a play (no land) is {@code RevealTopCardOfLibraryEffect} +
 * {@code CastCardEffect.of(Subjects.revealedThisWay(), filter).withoutPayingItsManaCost()} (Descendants' Path), and
 * "if you don't cast it, X" a later {@code ConditionalEffect(NotCondition(HappenedThisWay.cast()), X)} (Yennett).</p>
 */
public record RevealTopCardMayPlayFreeEffect(LookDestination notPlayedDestination,
                                             UUID libraryOwnerId)
        implements CardEffect {

    public RevealTopCardMayPlayFreeEffect(LookDestination notPlayedDestination) {
        this(notPlayedDestination, null);
    }
}
