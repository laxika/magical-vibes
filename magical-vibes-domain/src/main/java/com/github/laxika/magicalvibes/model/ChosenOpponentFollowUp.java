package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.UUID;

/**
 * What a resolution goes on with once its controller has chosen the opponent an "an opponent" instruction names, in
 * the middle of that resolution: after an exile, a search, a reveal or a pile choice, when the instruction is applied
 * (CR 608.2d). Each record holds what its flow has done so far; the engine's {@code ChosenOpponentSupport} asks the
 * question and hands the answer to the flow's continuation.
 */
public sealed interface ChosenOpponentFollowUp {

    /** Whether the other players aren't told who was chosen ("secretly choose an opponent"). */
    default boolean secret() {
        return false;
    }

    /** The chosen opponent gains control of the permanents still on the battlefield, all at once. */
    record GainControlOfPermanents(List<UUID> permanentIds, String sourceCardName) implements ChosenOpponentFollowUp {
        public GainControlOfPermanents {
            permanentIds = List.copyOf(permanentIds);
        }
    }

    /**
     * The source remembers the opponent {@code chooserId} chose, for the abilities it gained through {@code gainLink}
     * ({@code null}: its own).
     */
    record RememberedBySource(UUID sourcePermanentId, UUID chooserId, boolean secret, String gainLink)
            implements ChosenOpponentFollowUp {}

    /** The resolving ability's source is exiled and returns under the opponent's control. */
    record ReturnSourceUnderTheirControl() implements ChosenOpponentFollowUp {}

    /** Abstract Performance: the two exiled piles, before an opponent chooses the one put into the graveyard. */
    record AbstractPerformancePiles(Card sourceCard, UUID controllerId, List<Card> faceDownPile,
                                    List<Card> faceUpPile) implements ChosenOpponentFollowUp {
        public AbstractPerformancePiles {
            faceDownPile = List.copyOf(faceDownPile);
            faceUpPile = List.copyOf(faceUpPile);
        }
    }

    /** Hostile Negotiations: the pile turned face up, before an opponent chooses a pile (the piles stay queued). */
    record HostileNegotiationsPiles(boolean pile1FaceUp) implements ChosenOpponentFollowUp {}

    /** Turtles Forever: the revealed cards, before an opponent chooses two of them. */
    record TurtlesForeverReveal(UUID controllerId, List<Card> revealedCards) implements ChosenOpponentFollowUp {
        public TurtlesForeverReveal {
            revealedCards = List.copyOf(revealedCards);
        }
    }

    /** Verdant Mastery cast for {3}{G}: the revealed basic lands, before one is put under an opponent's control. */
    record VerdantMasteryReveal(UUID controllerId, List<Card> revealedLands) implements ChosenOpponentFollowUp {
        public VerdantMasteryReveal {
            revealedLands = List.copyOf(revealedLands);
        }
    }
}
