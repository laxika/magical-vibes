package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.FreeCastKickerOffer;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.SplitCardCast;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;
import java.util.Objects;
import java.util.Set;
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
    public sealed interface PausedCast permits ExileCast, QueueCast, HandCast, HandOfferCast, LibraryCast,
            RevealedCast, SplitCast, LibraryTopCast, GraveyardCardCast, GraveyardPlay, AfterTargets,
            AfterGraveyardTargets, AfterModes, QueueEntryCast, CopyCast, ParadigmCast, GraveyardCastMana {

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
     * A copy of a card cast from exile without paying its mana cost through a "you may cast the copy" question
     * ({@link CopyImprintedCardAndMayCastCopyEffect} with named cards); the copy stays in exile until it is cast.
     *
     * @param ability the answered question
     * @param xValue  the value of X the copy is cast with
     */
    public record CopyCast(PendingMayAbility ability, int xValue) implements PausedCast {
        public CopyCast {
            Objects.requireNonNull(ability, "ability");
        }
    }

    /**
     * A Paradigm copy cast from exile without paying its mana cost; the copy stays in exile until it is cast.
     *
     * @param exileCardId the copy's id in exile
     */
    public record ParadigmCast(UUID exileCardId) implements PausedCast {
        public ParadigmCast {
            Objects.requireNonNull(exileCardId, "exileCardId");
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
     * A graveyard cast that pays mana (its mana cost, or a chosen tier's or kicker's cost) whose mana the caster's pool
     * doesn't cover once all its targets are chosen: it pauses on a question with that mana as its cost, so the caster
     * may activate mana abilities before its total cost is paid (CR 601.2g, 601.2h). Accepted, the mana is paid from
     * the pool and the prepared spell's cast goes on; declined, or still unpaid, the card isn't cast and stays in its
     * owner's graveyard.
     *
     * @param entry the prepared spell, its targets named on it
     */
    public record GraveyardCastMana(StackEntry entry) implements PausedCast {
        public GraveyardCastMana {
            Objects.requireNonNull(entry, "entry");
        }
    }

    /**
     * A modal free cast paused on its cost-increase payment after its mode was chosen, the mode needing no target: the
     * mode is chosen before the total cost is determined and its mana paid (CR 601.2b, 601.2f, 601.2g). Paid,
     * {@code modeChoice} is completed again with {@code chosenLabel}, paying from the pool; declined, {@code origin} is
     * answered as declined. A mode that needs a target defers its payment to the target choice instead
     * ({@link Deferred}).
     *
     * @param origin      the cast flow the mode choice belongs to
     * @param modeChoice  the completed mode choice
     * @param chosenLabel the mode chosen
     */
    public record AfterModes(PausedCast origin, ChoiceContext modeChoice, String chosenLabel) implements PausedCast {
        public AfterModes {
            Objects.requireNonNull(origin, "origin");
            Objects.requireNonNull(modeChoice, "modeChoice");
            Objects.requireNonNull(chosenLabel, "chosenLabel");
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

    /** A mandatory cast from a hand ({@link CastCardWithoutPayingManaCostIfAbleEffect}); the card stays there. */
    public record HandCast() implements PausedCast {
    }

    /**
     * An accepted "you may cast it from a hand" offer ({@link MayCastFromHandWithoutPayingManaCostEffect}) cast for
     * generic mana rather than its mana cost; the card stays in the hand until it is paid for, and the offer is answered
     * again with the payment's answer.
     *
     * @param ability         the accepted offer
     * @param baseGenericCost the generic mana it is cast for ("by paying {2}", CR 118.9)
     */
    public record HandOfferCast(PendingMayAbility ability, int baseGenericCost) implements PausedCast {
        public HandOfferCast {
            Objects.requireNonNull(ability, "ability");
        }
    }

    /**
     * A card found or revealed by a library search and cast from there ({@code LibraryChoiceHandlerService}). It has
     * left its zone, so a card that isn't cast goes to {@code ifNotCast}.
     *
     * @param ownerId             the card's owner, whose library or hand {@code ifNotCast} names
     * @param discoverValue       the discover value of a discover cast, or null
     * @param grantHaste          whether a creature spell's permanent gains haste
     * @param sacrificeAtEndStep  whether that permanent is sacrificed at the next end step
     * @param spellManaValueLimit the largest mana value a modal spell's chosen spell may have
     * @param ifNotCast           where a card that isn't cast goes
     * @param physicalCard        the card cast, when the paused card is one of its faces (an Adventure), else null
     * @param faces               the faces the card may still be cast as (CR 716.3a, 712.8b); empty for any
     * @param baseGenericCost     the generic mana it is cast for rather than its mana cost ("by paying {1}", CR
     *                            118.9); 0 for a cast without paying its mana cost
     */
    public record LibraryCast(UUID ownerId, Integer discoverValue, boolean grantHaste, boolean sacrificeAtEndStep,
                              int spellManaValueLimit, IfNotCast ifNotCast, Card physicalCard,
                              Set<SpellFace> faces, int baseGenericCost) implements PausedCast {
        public LibraryCast {
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(ifNotCast, "ifNotCast");
            faces = faces == null ? Set.of() : Set.copyOf(faces);
            if (baseGenericCost < 0) {
                throw new IllegalArgumentException("Negative base cost: " + baseGenericCost);
            }
        }

        public LibraryCast(UUID ownerId, Integer discoverValue, boolean grantHaste, boolean sacrificeAtEndStep,
                           int spellManaValueLimit, IfNotCast ifNotCast, Card physicalCard, Set<SpellFace> faces) {
            this(ownerId, discoverValue, grantHaste, sacrificeAtEndStep, spellManaValueLimit, ifNotCast, physicalCard,
                    faces, 0);
        }

        public LibraryCast(UUID ownerId, Integer discoverValue, boolean grantHaste, boolean sacrificeAtEndStep,
                           int spellManaValueLimit, IfNotCast ifNotCast) {
            this(ownerId, discoverValue, grantHaste, sacrificeAtEndStep, spellManaValueLimit, ifNotCast, null,
                    Set.of());
        }

        /** This cast of {@code card} as one of {@code faces}. */
        public LibraryCast castAs(Card card, Set<SpellFace> faces) {
            return new LibraryCast(ownerId, discoverValue, grantHaste, sacrificeAtEndStep, spellManaValueLimit,
                    ifNotCast, card, faces, baseGenericCost);
        }

        /** This cast for {@code genericMana} rather than its mana cost (CR 118.9). */
        public LibraryCast payingRatherThanManaCost(int genericMana) {
            return new LibraryCast(ownerId, discoverValue, grantHaste, sacrificeAtEndStep, spellManaValueLimit,
                    ifNotCast, physicalCard, faces, genericMana);
        }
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
        /** Its owner's graveyard, from exile (madness, CR 702.35a). */
        GRAVEYARD,
        /** Outside the game, where it still is. */
        STAYS_OUTSIDE_GAME,
        /** The command zone, where it still is. */
        STAYS_IN_COMMAND_ZONE
    }

    /**
     * A revealed card held outside every zone ({@code MayCastHandlerService.castRevealedCardWithoutPaying}).
     *
     * @param ownerId          the card's owner
     * @param cardsToBottom    the other held cards, put on the bottom of the owner's library with the card if it
     *                         isn't cast; null when a card that isn't cast goes to its owner's graveyard instead
     * @param deferCompletion  whether the paused caller ends the input itself
     */
    public record RevealedCast(UUID ownerId, List<Card> cardsToBottom, boolean deferCompletion) implements PausedCast {
        public RevealedCast {
            Objects.requireNonNull(ownerId, "ownerId");
            cardsToBottom = cardsToBottom == null ? null : List.copyOf(cardsToBottom);
        }
    }

    /** A split card's chosen half, with its targets chosen, about to be put onto the stack. */
    public record SplitCast(SplitCardCast.Targeting targeting) implements PausedCast {
        public SplitCast {
            Objects.requireNonNull(targeting, "targeting");
        }

        @Override
        public int baseGenericCost() {
            return targeting.cast().baseGenericCost();
        }
    }

    /**
     * The top card of a library played without paying its mana cost through a "you may play it" question
     * ({@link LookAtTopCardMayPlayLandOrCastFreeEffect}); the card stays on top until it is cast.
     *
     * @param ability              the answered "you may play it" question
     * @param notPlayedDestination where a card that isn't played goes
     * @param publiclyRevealed     whether the card was revealed to every player
     */
    public record LibraryTopCast(PendingMayAbility ability, LookDestination notPlayedDestination,
                                 boolean publiclyRevealed) implements PausedCast {
        public LibraryTopCast {
            Objects.requireNonNull(ability, "ability");
            Objects.requireNonNull(notPlayedDestination, "notPlayedDestination");
        }
    }

    /**
     * A card cast from a graveyard without paying its mana cost, or for the generic mana its
     * {@link CastCardEffect#alternativeGenericCost()} names ({@link CastCardEffect}), with its announced X and modes
     * ({@code null} before they are chosen); the card stays in the graveyard until it is cast.
     */
    public record GraveyardCardCast(PendingMayAbility ability, CastCardEffect castEffect, Integer chosenX,
                                    List<Integer> chosenModes) implements PausedCast {
        public GraveyardCardCast {
            Objects.requireNonNull(ability, "ability");
            Objects.requireNonNull(castEffect, "castEffect");
            chosenModes = chosenModes == null ? null : List.copyOf(chosenModes);
        }

        @Override
        public int baseGenericCost() {
            return castEffect.alternativeGenericCost() == null ? 0 : castEffect.alternativeGenericCost();
        }
    }

    /**
     * A card played from a graveyard without paying its mana cost
     * ({@link PlayTargetCardFromGraveyardWithoutPayingManaCostEffect} and the other graveyard plays); the card stays in
     * the graveyard until it is cast.
     *
     * @param filter                   what the card must still match, or null
     * @param graveyardOwnerId         whose graveyard the card must still be in
     * @param exileInsteadOfGraveyard  whether the spell is exiled instead of going to a graveyard
     * @param allowLand                whether a land card may be played
     */
    public record GraveyardPlay(PendingMayAbility ability, CardPredicate filter, UUID graveyardOwnerId,
                                boolean exileInsteadOfGraveyard, boolean allowLand) implements PausedCast {
        public GraveyardPlay {
            Objects.requireNonNull(ability, "ability");
            Objects.requireNonNull(graveyardOwnerId, "graveyardOwnerId");
        }
    }

    public PayFreeCastCostIncreaseEffect {
        Objects.requireNonNull(cardId, "cardId");
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(paused, "paused");
    }
}
