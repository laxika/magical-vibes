package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import java.util.Objects;

/**
 * "Put the rest on the bottom of their owners' libraries", "put that card on top of its owner's library", "puts all
 * the cards from their graveyard on the bottom of their library in a random order": each card {@code cards} names
 * that is in a graveyard, in exile, in a hand or outside the game, or still revealed in that library (CR 701.20b:
 * {@code Subjects.revealedThisWay()}, "the rest on the bottom") or found there by a search ("then shuffle and put that
 * card on top": {@code Subjects.foundThisWay()} behind the shuffle, CR 701.24b), goes there, all as one event, each owner ordering
 * their own unless the order is random (CR 401.4). A card the subject finds in another zone stays there. Records
 * {@code StepKind.PUT_INTO_LIBRARY}: "if you do, draw a card", "then draw that many cards".
 *
 * <p>A card of the planar deck (one a planar-deck reveal named: "put the rest of the revealed cards on the bottom of
 * your planar deck") goes back into the planar deck instead, never leaving the command zone (CR 311.2, 312.2); the
 * planar controller orders them on the bottom unless the order is random. Several planar cards put on top keep the
 * order they are named in (no card does that).
 *
 * <p>"Shuffle it into its owner's library", "you shuffle up to four cards from your graveyard into your library" is
 * {@link #shuffledIn}: the cards go into their owners' libraries, each of which is then shuffled once, and the step
 * records {@code StepKind.SHUFFLE_INTO_LIBRARY} instead (how many each owner shuffled in: "then draw that many
 * cards", "if you do"). A library none of the cards went into is shuffled only when {@code alwaysShuffled} names its
 * player: the text names a specific object or a set that may be empty (CR 701.24c, 701.24d); a choice that was
 * impossible shuffles nothing (See Beyond's and Lat-Nam's Legacy's rulings).
 *
 * @param cards          the cards put into the library
 * @param onTop          on top; otherwise on the bottom (unused when shuffled in)
 * @param randomOrder    "in a random order" (unused when shuffled in)
 * @param shuffled       shuffled into the library rather than put in a position
 * @param alwaysShuffled when shuffled in, the players whose library is shuffled even if none of the cards went into
 *                       it; {@code null} for none
 * @param cardsAbove     when put on top, how many of the library's cards stay above it ("third from the top": 2); on the
 *                       bottom of a library with fewer (CR 401.7)
 * @param arrangedBy     who puts them there and orders several of them, "look at the top five cards of target opponent's
 *                       library ... and the rest on top of their library in any order" ({@link #arrangedBy(PlayerSubject)});
 *                       {@code null} for each owner (CR 401.4)
 * @param asPicked       in the order the cards were picked, one after another, each on top of the one before, without
 *                       asking for an order ({@link #asTheyWerePicked()})
 */
public record PutCardsIntoLibraryEffect(CardSubject cards, boolean onTop, boolean randomOrder, boolean shuffled,
                                        PlayerSubject alwaysShuffled, int cardsAbove, PlayerSubject arrangedBy,
                                        boolean asPicked)
        implements CardEffect {

    public PutCardsIntoLibraryEffect {
        Objects.requireNonNull(cards, "cards");
        if (cards instanceof CardSubject.InLibrary) {
            throw new IllegalArgumentException("The cards are put there from another zone: " + cards);
        }
        if (alwaysShuffled != null && !shuffled) {
            throw new IllegalArgumentException("Only a shuffle shuffles a library: " + alwaysShuffled);
        }
        if (alwaysShuffled != null && alwaysShuffled.declaresTarget() && cards.declaresTarget()) {
            throw new IllegalArgumentException("Either the player or the cards declare the target: " + alwaysShuffled
                    + ", " + cards);
        }
        if (cardsAbove < 0 || cardsAbove > 0 && !onTop) {
            throw new IllegalArgumentException("Only cards put on top go below others: " + cardsAbove);
        }
        if (asPicked && (!onTop || randomOrder || shuffled)) {
            throw new IllegalArgumentException("Only cards put on top in any order keep the order they were picked in");
        }
        if (arrangedBy != null && (shuffled || arrangedBy.declaresTarget())) {
            throw new IllegalArgumentException("Only cards put in a position are arranged, by no target of this step: "
                    + arrangedBy);
        }
    }

    /** Put in a position: on top or on the bottom, in any or a random order. */
    public PutCardsIntoLibraryEffect(CardSubject cards, boolean onTop, boolean randomOrder) {
        this(cards, onTop, randomOrder, false, null, 0, null, false);
    }

    /** "On the bottom of its owner's library", "in any order". */
    public static PutCardsIntoLibraryEffect onBottom(CardSubject cards) {
        return new PutCardsIntoLibraryEffect(cards, false, false);
    }

    /** "On the bottom of their library in a random order". */
    public static PutCardsIntoLibraryEffect onBottomInRandomOrder(CardSubject cards) {
        return new PutCardsIntoLibraryEffect(cards, false, true);
    }

    /** "On top of its owner's library", "in any order". */
    public static PutCardsIntoLibraryEffect onTop(CardSubject cards) {
        return new PutCardsIntoLibraryEffect(cards, true, false);
    }

    /** "Put that card third from the top" ({@code n} is 3): one card with {@code n - 1} cards above it. */
    public static PutCardsIntoLibraryEffect nthFromTop(CardSubject card, int n) {
        return new PutCardsIntoLibraryEffect(card, true, false, false, null, n - 1, null, false);
    }

    /** "Their owners shuffle those cards into their libraries": only libraries a card went into are shuffled. */
    public static PutCardsIntoLibraryEffect shuffledIn(CardSubject cards) {
        return new PutCardsIntoLibraryEffect(cards, false, false, true, null, 0, null, false);
    }

    /**
     * "Shuffle it into its owner's library", "you shuffle up to four cards from your graveyard into your library": also
     * the library of each player {@code players} names, when none of the cards went into it (CR 701.24c, 701.24d).
     * "Target player shuffles up to three target cards from their graveyard into their library" is this of
     * {@code Subjects.targetPlayer()}, which declares that target: the player does the shuffling, so once they are an
     * illegal target nothing moves either (CR 608.2b).
     */
    public PutCardsIntoLibraryEffect alwaysShuffling(PlayerSubject players) {
        return new PutCardsIntoLibraryEffect(cards, false, false, true, Objects.requireNonNull(players, "players"), 0,
                null, false);
    }

    /**
     * "You ... put the rest back on top of that player's library in any order": {@code player}, who looked at the cards,
     * puts them there in the order they choose, whoever owns them.
     */
    public PutCardsIntoLibraryEffect arrangedBy(PlayerSubject player) {
        return new PutCardsIntoLibraryEffect(cards, onTop, randomOrder, shuffled, alwaysShuffled, cardsAbove,
                Objects.requireNonNull(player, "player"), asPicked);
    }

    /**
     * "Put up to two of them on top of your library in any order", where the player picked them one after another
     * ({@link ChooseCardEffect#pickingInSearchWindow}): the last card picked goes on top.
     */
    public PutCardsIntoLibraryEffect asTheyWerePicked() {
        return new PutCardsIntoLibraryEffect(cards, onTop, randomOrder, shuffled, alwaysShuffled, cardsAbove,
                arrangedBy, true);
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return CardSubject.graveyardTargetsOf(cards);
    }

    /**
     * Moves only its target cards, so with none chosen ("up to N", CR 601.2c) it does nothing, unless a library is
     * shuffled either way.
     */
    @Override
    public boolean actsOnlyOnItsTargets() {
        return alwaysShuffled == null && !graveyardTargets().isEmpty();
    }

    @Override
    public TargetSpec targetSpec() {
        return alwaysShuffled != null && alwaysShuffled.declaresTarget()
                ? TargetSpec.benign(TargetPredicates.player()) : cards.targetSpec();
    }

    @Override
    public boolean targetsAllExiledCardsInAbility() {
        return cards instanceof CardSubject.TargetExiledCard target && !target.exiledWithSource();
    }
}
