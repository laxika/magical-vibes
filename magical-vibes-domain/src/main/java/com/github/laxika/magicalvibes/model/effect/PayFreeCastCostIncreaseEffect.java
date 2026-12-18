package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.FreeCastKickerOffer;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The mana payment of a spell being cast "without paying its mana cost" whose cost increases (CR 601.2f) the caster's
 * mana pool doesn't cover: a "you may" question with the increase as its mana cost, so the caster may activate mana
 * abilities before paying (CR 601.2g, 608.2g). Paid, the paused cast goes on; declined or still unpaid, the card is
 * not cast and goes where its cast flow puts a card it doesn't cast. A cast for generic mana rather than its mana cost
 * ("by paying {1}", CR 118.9) is asked the same way, that mana included ({@link PausedCast#baseGenericCost()}).
 * Engine-made only, never written on a card.
 *
 * @param cardId the card being cast (its exile id for an exile cast)
 * @param zone   the zone it is cast from, which the cost increase is judged for
 * @param paused the cast flow that paused, with what it needs to go on
 */
public record PayFreeCastCostIncreaseEffect(UUID cardId, Zone zone, PausedCast paused) implements CardEffect {

    /** The cast flow the payment paused. */
    public sealed interface PausedCast permits ExileCast, QueueCast, AfterTargets, AfterGraveyardTargets,
            QueueEntryCast {

        /**
         * The generic mana the spell is cast for rather than its mana cost (CR 118.9), its cost increases and
         * reductions applied to it (CR 601.2f, 118.9d); 0 for a cast without paying its mana cost.
         */
        default int baseGenericCost() {
            return 0;
        }

        /**
         * The spell's chosen targets, which its targeting cost changes are judged for (Icefall Regent, CR 601.2f);
         * empty before they are chosen.
         */
        default List<UUID> targetIds() {
            return List.of();
        }
    }

    /**
     * A targeted free cast whose cost-increase payment waits for its targets: the total cost is determined and its
     * mana paid only after the targets are chosen (CR 601.2c, 601.2f, 601.2g). Until then the card stays where its
     * cast flow left it, so declining the payment leaves it where {@code origin} puts a card it doesn't cast.
     *
     * @param zone   the zone the card is cast from, which the cost increase is judged for
     * @param origin the cast flow, answered as declined when the payment isn't made
     */
    public record Deferred(Zone zone, PausedCast origin) {
        public Deferred {
            Objects.requireNonNull(zone, "zone");
            Objects.requireNonNull(origin, "origin");
        }
    }

    /**
     * A free cast paused on its cost-increase payment after its targets were chosen ({@link Deferred}). Paid, the
     * target choice is completed again with {@code chosenId} and isn't checked again: a mana ability activated while
     * the payment was asked may have made the target illegal, and the spell is still cast (CR 601.2g, 608.2b).
     * Declined, {@code origin} is answered as declined.
     *
     * @param origin       the cast flow that deferred the payment
     * @param targetChoice the completed target choice
     * @param chosenId     the target chosen last
     * @param targetIds    every chosen target
     */
    public record AfterTargets(PausedCast origin, PermanentChoiceContext targetChoice, UUID chosenId,
                               List<UUID> targetIds) implements PausedCast {
        public AfterTargets {
            Objects.requireNonNull(origin, "origin");
            Objects.requireNonNull(targetChoice, "targetChoice");
            Objects.requireNonNull(chosenId, "chosenId");
            targetIds = List.copyOf(targetIds);
        }

        @Override
        public int baseGenericCost() {
            return origin.baseGenericCost();
        }
    }

    /**
     * A free cast paused on its cost-increase payment ({@link Deferred}) after its graveyard card targets, chosen once
     * its other targets were, all its targets being chosen before its total cost is paid (CR 601.2c, 601.2g, 601.2h).
     * Paid, the prepared spell's cast goes on with those cards as its targets; declined, {@code origin} is answered as
     * declined.
     *
     * @param origin    the cast flow that deferred the payment
     * @param entry     the prepared spell, its graveyard card targets named on it
     * @param targetIds its targets other than those graveyard cards
     */
    public record AfterGraveyardTargets(PausedCast origin, StackEntry entry, List<UUID> targetIds)
            implements PausedCast {
        public AfterGraveyardTargets {
            Objects.requireNonNull(origin, "origin");
            Objects.requireNonNull(entry, "entry");
            targetIds = List.copyOf(targetIds);
        }

        @Override
        public int baseGenericCost() {
            return origin.baseGenericCost();
        }
    }

    /**
     * An untargeted spell of the free-cast queue with its modes chosen, about to be put onto the stack
     * ({@code ExileFreeCastQueueSupport}): its modes were chosen before its cost increases are paid (CR 601.2b,
     * 601.2g).
     *
     * @param entry        the prepared spell
     * @param physicalCard the exiled card it is cast from
     */
    public record QueueEntryCast(StackEntry entry, Card physicalCard) implements PausedCast {
        public QueueEntryCast {
            Objects.requireNonNull(entry, "entry");
            Objects.requireNonNull(physicalCard, "physicalCard");
        }
    }

    /** A single cast from exile ({@code ExileFreeCastSupport}), resumed with its options. */
    public record ExileCast(FreeCastKickerOffer offer) implements PausedCast {
        public ExileCast {
            Objects.requireNonNull(offer, "offer");
        }

        @Override
        public int baseGenericCost() {
            return offer.baseGenericCost();
        }
    }

    /** The next spell of the free-cast queue ({@code ExileFreeCastQueueSupport}), still first in the queue. */
    public record QueueCast() implements PausedCast {
    }

    /** Where a library-search card that isn't cast goes. */
    public enum IfNotCast {
        /** The bottom of its owner's library. */
        LIBRARY_BOTTOM,
        /** The top of its owner's library. */
        LIBRARY_TOP,
        /** Its owner's library, at a random position (it is shuffled in). */
        LIBRARY_SHUFFLED_IN,
        /** Exile, where it still is. */
        STAYS_EXILED,
        /** Its owner's hand. */
        HAND,
        /** Its owner's graveyard, where it still is. */
        STAYS_IN_GRAVEYARD,
        /** Its owner's graveyard, from exile (madness, CR 702.35a) or a library. */
        GRAVEYARD,
        /** Exile, from its owner's library (the top card an offer looked at). */
        EXILED,
        /** Outside the game, where it still is. */
        STAYS_OUTSIDE_GAME,
        /** The command zone, where it still is. */
        STAYS_IN_COMMAND_ZONE
    }

    public PayFreeCastCostIncreaseEffect {
        Objects.requireNonNull(cardId, "cardId");
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(paused, "paused");
    }
}
