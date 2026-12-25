package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.UUID;

/**
 * What a {@link PendingInteraction.YesNoPick}'s answer does: whether to go on with a process, or which of two piles to
 * take ("yes" is pile 1). Each record is answered by the engine's yes/no choice continuation for its class.
 */
public sealed interface YesNoContext {

    /** Which of two piles of exiled cards to play lands and cast spells from; the piles are kept to be valued. */
    record PlayFromPile(List<UUID> pile1CardIds, List<UUID> pile2CardIds) implements YesNoContext {
        public PlayFromPile {
            pile1CardIds = List.copyOf(pile1CardIds);
            pile2CardIds = List.copyOf(pile2CardIds);
        }
    }

    /** Which of the two face-down piles of {@link PendingHostileNegotiations} its controller turns face up. */
    record TurnPileFaceUp() implements YesNoContext {
    }

    /** Which of the two piles of {@link PendingHostileNegotiations} an opponent has put into its controller's hand. */
    record PileToHand() implements YesNoContext {
    }

    /** Whether to reveal the next card of the library, take it and lose life equal to its mana value. */
    record RevealNextCardForLife(String sourceName) implements YesNoContext {
    }

    /** Whether to repeat the process kept in {@link GameData#forbiddenRitual}. */
    record SacrificeAgain(String sourceName) implements YesNoContext {
    }

    /** Whether to put the exiled permanent card {@code cardId} onto the battlefield and exile the next one. */
    record PutExiledPermanentOntoBattlefield(UUID cardId, String sourceName) implements YesNoContext {
    }

    /**
     * Whether to pay 1 life to put {@code lookedAt} on the bottom of the library and look at as many more; the cards
     * are out of the library while this is asked.
     */
    record PayLifeToLookAtMore(List<Card> lookedAt) implements YesNoContext {
        public PayLifeToLookAtMore {
            lookedAt = List.copyOf(lookedAt);
        }
    }
}
