package com.github.laxika.magicalvibes.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Where a permanent leaving the battlefield is being put (see {@link DepartureIntent}). A replacement effect may send
 * it somewhere else (CR 614.6), so what became of it is read from the departure's outcome, never from here.
 */
public sealed interface Destination {

    Zone zone();

    static Destination graveyard() {
        return new Graveyard(null);
    }

    static Destination exile() {
        return new Exile(null, false);
    }

    /** Exiled with the permanent {@code sourcePermanentId}, or with nothing when it is {@code null}. */
    static Destination exiledWith(UUID sourcePermanentId) {
        return new Exile(sourcePermanentId, false);
    }

    static Destination exileFaceDown() {
        return new Exile(null, true);
    }

    static Destination hand() {
        return new Hand();
    }

    static Destination commandZone() {
        return new CommandZone();
    }

    static Destination libraryTop() {
        return libraryFromTop(0);
    }

    static Destination libraryBottom() {
        return new Library(Library.Position.BOTTOM, 0);
    }

    /** Below the top {@code index} cards of its owner's library, or on the bottom when it has fewer. */
    static Destination libraryFromTop(int index) {
        return new Library(Library.Position.FROM_TOP, index);
    }

    /**
     * Into its owner's library, which the caller shuffles afterwards: also when nothing arrives there (CR 701.24c),
     * and once for everything the effect shuffles into it.
     */
    static Destination libraryToShuffle() {
        return new Library(Library.Position.ANYWHERE, 0);
    }

    /** Onto the stack, as the caller casts its card from the battlefield; the caller puts it there. */
    static Destination stack() {
        return new Unplaced(Zone.STACK);
    }

    /** Out of the game; the caller keeps its card. */
    static Destination outsideGame() {
        return new Unplaced(Zone.OUTSIDE_GAME);
    }

    /** {@code playerId}'s graveyard, or its owner's when {@code null}. */
    record Graveyard(UUID playerId) implements Destination {
        @Override
        public Zone zone() {
            return Zone.GRAVEYARD;
        }
    }

    record Exile(UUID exiledWithId, boolean faceDown) implements Destination {
        @Override
        public Zone zone() {
            return Zone.EXILE;
        }
    }

    record Hand() implements Destination {
        @Override
        public Zone zone() {
            return Zone.HAND;
        }
    }

    record CommandZone() implements Destination {
        @Override
        public Zone zone() {
            return Zone.COMMAND;
        }
    }

    /** @param index how many cards stay above it, read only for {@link Position#FROM_TOP} */
    record Library(Position position, int index) implements Destination {

        public enum Position {
            FROM_TOP,
            BOTTOM,
            /** Somewhere in a library that is about to be shuffled, so nobody orders the cards. */
            ANYWHERE
        }

        public Library {
            Objects.requireNonNull(position, "position");
        }

        @Override
        public Zone zone() {
            return Zone.LIBRARY;
        }
    }

    /** A zone the caller puts the card in itself. */
    record Unplaced(Zone zone) implements Destination {
        public Unplaced {
            Objects.requireNonNull(zone, "zone");
        }
    }
}
