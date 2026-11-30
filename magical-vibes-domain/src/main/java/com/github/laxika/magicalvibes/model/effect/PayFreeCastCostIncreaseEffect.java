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
 * not cast and goes where its cast flow puts a card it doesn't cast. Engine-made only, never written on a card.
 *
 * @param cardId the card being cast (its exile id for an exile cast)
 * @param zone   the zone it is cast from, which the cost increase is judged for
 * @param paused the cast flow that paused, with what it needs to go on
 */
public record PayFreeCastCostIncreaseEffect(UUID cardId, Zone zone, PausedCast paused) implements CardEffect {

    /** The cast flow the payment paused. */
    public sealed interface PausedCast permits ExileCast, QueueCast, HandCast, LibraryCast, RevealedCast, SplitCast,
            LibraryTopCast, GraveyardSpellCast, GraveyardCardCast, GraveyardPlay, CastOneOtherToHand, AfterTargets,
            AfterModes, QueueEntryCast {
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
     */
    public record AfterTargets(PausedCast origin, PermanentChoiceContext targetChoice, UUID chosenId)
            implements PausedCast {
        public AfterTargets {
            Objects.requireNonNull(origin, "origin");
            Objects.requireNonNull(targetChoice, "targetChoice");
            Objects.requireNonNull(chosenId, "chosenId");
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
    }

    /** The next spell of the free-cast queue ({@code ExileFreeCastQueueSupport}), still first in the queue. */
    public record QueueCast() implements PausedCast {
    }

    /** A mandatory cast from a hand ({@link CastCardWithoutPayingManaCostIfAbleEffect}); the card stays there. */
    public record HandCast() implements PausedCast {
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
     */
    public record LibraryCast(UUID ownerId, Integer discoverValue, boolean grantHaste, boolean sacrificeAtEndStep,
                              int spellManaValueLimit, IfNotCast ifNotCast, Card physicalCard,
                              Set<SpellFace> faces) implements PausedCast {
        public LibraryCast {
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(ifNotCast, "ifNotCast");
            faces = faces == null ? Set.of() : Set.copyOf(faces);
        }

        public LibraryCast(UUID ownerId, Integer discoverValue, boolean grantHaste, boolean sacrificeAtEndStep,
                           int spellManaValueLimit, IfNotCast ifNotCast) {
            this(ownerId, discoverValue, grantHaste, sacrificeAtEndStep, spellManaValueLimit, ifNotCast, null,
                    Set.of());
        }

        /** This cast of {@code card} as one of {@code faces}. */
        public LibraryCast castAs(Card card, Set<SpellFace> faces) {
            return new LibraryCast(ownerId, discoverValue, grantHaste, sacrificeAtEndStep, spellManaValueLimit,
                    ifNotCast, card, faces);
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
        HAND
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
    }

    /**
     * The top card of a library played without paying its mana cost through a "you may play it" question
     * ({@link RevealTopCardMayPlayFreeEffect}); the card stays on top until it is cast.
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
     * An instant or sorcery card cast from a graveyard without paying its mana cost
     * ({@link CastTargetInstantOrSorceryFromGraveyardEffect}); the card stays in the graveyard until it is cast.
     */
    public record GraveyardSpellCast(PendingMayAbility ability, CastTargetInstantOrSorceryFromGraveyardEffect castEffect,
                                     int maxSpellManaValue) implements PausedCast {
        public GraveyardSpellCast {
            Objects.requireNonNull(ability, "ability");
            Objects.requireNonNull(castEffect, "castEffect");
        }
    }

    /**
     * A card cast from a graveyard without paying its mana cost ({@link CastCardFromGraveyardEffect}), with its
     * announced X and mode; the card stays in the graveyard until it is cast.
     */
    public record GraveyardCardCast(PendingMayAbility ability, CastCardFromGraveyardEffect castEffect, Integer chosenX,
                                    Integer chosenMode) implements PausedCast {
        public GraveyardCardCast {
            Objects.requireNonNull(ability, "ability");
            Objects.requireNonNull(castEffect, "castEffect");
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

    /**
     * "You may cast one of them without paying its mana cost. Put the other into your hand" (Invasion of Alara): the
     * chosen card is cast from exile, and nothing moves until its cost increases are paid, after its mode and targets
     * (CR 601.2b, 601.2c, 601.2g). Paid, the chosen card leaves exile as it is cast and the other goes to the hand;
     * otherwise the caster chooses the card for the hand and the uncast one stays in exile (the card's ruling).
     *
     * @param playerId    the caster, whose hand and library the cards go to
     * @param searchCards the cards that may be cast or put into the hand
     * @param sourceCards every card the effect exiled
     * @param cardIndex   the index in {@code searchCards} of the card being cast
     */
    public record CastOneOtherToHand(UUID playerId, List<Card> searchCards, List<Card> sourceCards, int cardIndex)
            implements PausedCast {
        public CastOneOtherToHand {
            Objects.requireNonNull(playerId, "playerId");
            searchCards = List.copyOf(searchCards);
            sourceCards = List.copyOf(sourceCards);
        }

        /** The card being cast. */
        public Card chosenCard() {
            return searchCards.get(cardIndex);
        }
    }

    public PayFreeCastCostIncreaseEffect {
        Objects.requireNonNull(cardId, "cardId");
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(paused, "paused");
    }
}
