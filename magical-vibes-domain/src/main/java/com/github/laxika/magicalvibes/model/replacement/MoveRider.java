package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.ExileOpponentCreaturesInsteadOfDyingEffect;

import java.util.Objects;
import java.util.UUID;

/** What a replacement effect adds to a zone change besides the new destination (see {@link ZoneMoveEvent}). */
public sealed interface MoveRider {

    /**
     * Whether it is about the card where the replacement puts it, so it is gone when a later replacement sends the
     * card somewhere else (CR 616.1f).
     */
    default boolean aboutTheCard() {
        return false;
    }

    /** "... with a void counter on it", "... with three egg counters on it". */
    record Counters(CounterType type, int count) implements MoveRider {
        @Override
        public boolean aboutTheCard() {
            return true;
        }
    }

    /** "Reveal it and shuffle it into its owner's library instead." */
    record Revealed() implements MoveRider {
        @Override
        public boolean aboutTheCard() {
            return true;
        }
    }

    /** "Exile it instead. Return it to the battlefield at the beginning of the next end step." */
    record ReturnAtNextEndStep() implements MoveRider {
        @Override
        public boolean aboutTheCard() {
            return true;
        }
    }

    /** "Exile it instead", with rebound's delayed cast for {@code controllerId} (CR 702.88a). */
    record Rebound(UUID controllerId) implements MoveRider {
        @Override
        public boolean aboutTheCard() {
            return true;
        }
    }

    /** "... and it becomes plotted." */
    record Plotted() implements MoveRider {
        @Override
        public boolean aboutTheCard() {
            return true;
        }
    }

    /**
     * "Exile it instead. Return it to its owner's hand at the beginning of the next end step", {@code controllerId}
     * controlling the return. Whichever source does it, the outcome is the same.
     */
    record ReturnToHandAtNextEndStep(UUID controllerId, Card sourceCard) implements MoveRider {
        @Override
        public boolean aboutTheCard() {
            return true;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ReturnToHandAtNextEndStep rider && controllerId.equals(rider.controllerId);
        }

        @Override
        public int hashCode() {
            return controllerId.hashCode();
        }
    }

    /**
     * The card returned to its owner's hand is revealed there, or can't be played from there, until that player's next
     * turn. Whichever source does it, the outcome is the same.
     */
    record InHandUntilOwnersNextTurn(boolean revealed, boolean unplayable, UUID sourceId, String sourceName)
            implements MoveRider {
        @Override
        public boolean aboutTheCard() {
            return true;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof InHandUntilOwnersNextTurn rider
                    && revealed == rider.revealed && unplayable == rider.unplayable;
        }

        @Override
        public int hashCode() {
            return Objects.hash(revealed, unplayable);
        }
    }

    /** "... and its controller takes an extra turn after this one." */
    record ExtraTurn() implements MoveRider {
    }

    /** "... and its controller loses N life." */
    record LifeLoss(int amount, String sourceName) implements MoveRider {
    }

    /**
     * What an opponent's "if a creature an opponent controls would die, exile it instead" does besides: life for its
     * controller, or an effect for them. Two sources of one player with the same effect have the same outcome.
     */
    record OpponentReplacement(ExileOpponentCreaturesInsteadOfDyingEffect effect, Card sourceCard,
                               UUID controllerId, UUID sourcePermanentId) implements MoveRider {
        @Override
        public boolean equals(Object other) {
            return other instanceof OpponentReplacement rider
                    && effect.equals(rider.effect) && controllerId.equals(rider.controllerId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(effect, controllerId);
        }
    }
}
