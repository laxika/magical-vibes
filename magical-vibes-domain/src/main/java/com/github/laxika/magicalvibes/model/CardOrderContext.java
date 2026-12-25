package com.github.laxika.magicalvibes.model;

import java.util.UUID;

/**
 * What the answer to a {@link PendingInteraction.LibraryReorder} does when it is more than putting the cards back.
 * Each record is answered by the engine's card order continuation for its class.
 */
public sealed interface CardOrderContext {

    /**
     * Cards looked at and held out of the library: they go on its bottom and as many more are looked at
     * ({@code lookAgain}), or the library is shuffled and they go on top.
     */
    record LookedAtLibraryCards(boolean lookAgain) implements CardOrderContext {
    }

    /**
     * The deciding player's hand, which stays there, in the order {@code controllerId} reveals it one card at a time
     * for {@code sourceCard}'s ability.
     */
    record HandRevealOrder(Card sourceCard, UUID controllerId, UUID sourcePermanentId) implements CardOrderContext {
    }
}
