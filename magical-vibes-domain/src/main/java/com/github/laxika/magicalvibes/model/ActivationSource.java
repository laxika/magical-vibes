package com.github.laxika.magicalvibes.model;

import java.util.Objects;
import java.util.UUID;

/**
 * The object whose activated ability an {@link ActivationRequest} activates, and the zone it is activated from
 * (CR 113.6, 602.2): a permanent, or a card in a graveyard, a hand, exile, the command zone or a library, a spell on
 * the stack, or an emblem. Plain data naming the object by id, so a stopped activation keeps it to be made again and a
 * simulation copy activates it on its own state. A battlefield, graveyard or hand index the client sends is turned
 * into the id before the request is built: a card can move while a prompt of the activation is open, its id doesn't.
 */
public sealed interface ActivationSource {

    /** The zone the ability is activated from. */
    Zone zone();

    /** The permanent {@code permanentId}, whoever controls it: an ability "any player may activate" names another's. */
    record OnBattlefield(UUID permanentId) implements ActivationSource {
        public OnBattlefield {
            Objects.requireNonNull(permanentId, "permanentId");
        }

        @Override
        public Zone zone() {
            return Zone.BATTLEFIELD;
        }
    }

    /** The card {@code cardId} in {@code ownerId}'s graveyard (scavenge, unearth, embalm and the like). */
    record InGraveyard(UUID ownerId, UUID cardId) implements ActivationSource {
        public InGraveyard {
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(cardId, "cardId");
        }

        @Override
        public Zone zone() {
            return Zone.GRAVEYARD;
        }
    }

    /** The card {@code cardId} in {@code ownerId}'s hand (cycling, ninjutsu, channel, forecast and the like). */
    record InHand(UUID ownerId, UUID cardId) implements ActivationSource {
        public InHand {
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(cardId, "cardId");
        }

        @Override
        public Zone zone() {
            return Zone.HAND;
        }
    }

    /** The card {@code cardId} in exile (a suspended card's ability, Mister Immortal's). */
    record InExile(UUID cardId) implements ActivationSource {
        public InExile {
            Objects.requireNonNull(cardId, "cardId");
        }

        @Override
        public Zone zone() {
            return Zone.EXILE;
        }
    }

    /**
     * The spell on the stack whose card is {@code stackCardId}, as {@link StackEntry#isIdentifiedBy} names it: an
     * ability of a spell any player may activate (Lightning Storm).
     */
    record OnStack(UUID stackCardId) implements ActivationSource {
        public OnStack {
            Objects.requireNonNull(stackCardId, "stackCardId");
        }

        @Override
        public Zone zone() {
            return Zone.STACK;
        }
    }

    /**
     * The card {@code cardId} in {@code ownerId}'s command zone: an ability that moves it out of the command zone
     * functions there (CR 113.6m; Derevi, Empyrial Tactician).
     */
    record InCommandZone(UUID ownerId, UUID cardId) implements ActivationSource {
        public InCommandZone {
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(cardId, "cardId");
        }

        @Override
        public Zone zone() {
            return Zone.COMMAND;
        }
    }

    /**
     * The emblem at {@code emblemIndex} among {@code controllerId}'s emblems, in the order they were made; an emblem has
     * no id, and none leaves the command zone, so its index among its controller's doesn't shift.
     */
    record OfEmblem(UUID controllerId, int emblemIndex) implements ActivationSource {
        public OfEmblem {
            Objects.requireNonNull(controllerId, "controllerId");
        }

        @Override
        public Zone zone() {
            return Zone.COMMAND;
        }
    }

    /** The card {@code cardId} in {@code ownerId}'s library, found by a search (library ninjutsu). */
    record InLibrary(UUID ownerId, UUID cardId) implements ActivationSource {
        public InLibrary {
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(cardId, "cardId");
        }

        @Override
        public Zone zone() {
            return Zone.LIBRARY;
        }
    }
}
