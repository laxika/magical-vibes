package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Search {@code libraryOwner}'s library for up to {@code count} cards matching {@code filter} and move them
 * to {@code destination}, then that player shuffles. By default the library is target player's (this effect declares
 * the player target) — the other-library mirror of {@link SearchLibraryEffect}, which searches the searcher's own
 * library. {@code inLibraryOf} names another player: {@code targetPlayerDeclaredElsewhere()} when an earlier step
 * declares the player ("target opponent puts the cards from their hand on top of their library. Search that player's
 * library for that many cards", Head Games), {@code controllerOf(target())} beside a {@link DeclareTargetEffect}
 * ("choose target permanent an opponent controls. Search that player's library", Mimeofacture).
 *
 * <p>A {@code null} filter is an unrestricted search (any card): every card in the library is a
 * candidate, and one put into a hand is not revealed; a search for cards with a stated quality reveals what it puts
 * into a hand. The filter's {@code CardSharesNameWithPermanentsPredicate} and {@code CardSharesNameWithCardsPredicate}
 * are bound to what their subjects name as the search begins. The exile is face up; "exile it face down" is a step of the
 * card behind a {@code KEEP_IN_LIBRARY} search. A non-null filter narrows candidates and drives the prompt wording.
 *
 * <p>{@code canFailToFind} separates a search for a bare quantity ("three cards"), where the searcher
 * must find that many if they are there (CR 701.23d), from a search for cards with a stated quality or
 * an "up to" wording, neither of which obliges the searcher to find anything (CR 701.23b).
 *
 * <p>{@code searchPlayer} is who searches: {@code you()}, or the library's owner searching their own library
 * ({@code targetPlayerDeclaredElsewhere()}: this effect's own target spec declares the player).
 * The count is evaluated as the search begins: "that many" is {@code AmountThisWay} over an earlier step.
 *
 * <p>The search only finds, as {@link SearchLibraryEffect} does: the {@link #followingSteps} move the cards and shuffle.
 * {@code KEEP_IN_LIBRARY} has none, so the card's own steps move what was found and shuffle that player's library
 * ("exile it face down", "you may cast that card without paying its mana cost").
 *
 * <p>Replaced the {@code SearchTargetLibraryFor*} family (cards-to-exile, cards-to-graveyard,
 * card-to-battlefield-under-your-control, and card-to-exile-with-play-permission).
 */
public record SearchTargetLibraryEffect(DynamicAmount count,
                                        CardPredicate filter,
                                        LibrarySearchDestination destination,
                                        boolean canFailToFind,
                                        PlayerSubject searchPlayer,
                                        PlayerSubject libraryOwner,
                                        SearchParts.SameNameAsEach sameNameAsEach) implements CardEffect {

    /** Where a search of another library can put what it finds: each has its steps in {@link #followingSteps}. */
    private static final Set<LibrarySearchDestination> SUPPORTED_DESTINATIONS = Set.of(
            LibrarySearchDestination.EXILE,
            LibrarySearchDestination.GRAVEYARD,
            LibrarySearchDestination.BATTLEFIELD_UNDER_SEARCHER,
            LibrarySearchDestination.HAND,
            LibrarySearchDestination.KEEP_IN_LIBRARY);

    public SearchTargetLibraryEffect {
        if (!SUPPORTED_DESTINATIONS.contains(destination)) {
            throw new IllegalArgumentException(
                    "SearchTargetLibraryEffect does not support destination " + destination);
        }
        if (!(searchPlayer instanceof PlayerSubject.You
                || searchPlayer instanceof PlayerSubject.TargetPlayer target && !target.declaresTarget())) {
            throw new IllegalArgumentException("SearchTargetLibraryEffect is searched by you() or by the targeted player"
                    + " (targetPlayerDeclaredElsewhere(), this effect declares the target)");
        }
        Objects.requireNonNull(libraryOwner, "libraryOwner");
    }

    /** Up to {@code count} cards of {@code libraryOwner}'s library. */
    public SearchTargetLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                                     boolean canFailToFind, PlayerSubject searchPlayer, PlayerSubject libraryOwner) {
        this(count, filter, destination, canFailToFind, searchPlayer, libraryOwner, null);
    }

    /**
     * "For each of [permanents], search that player's library for a card with the same name as that permanent. Put those
     * cards onto the battlefield under your control, then that player shuffles" (Dichotomancy): one search.
     */
    public static SearchTargetLibraryEffect sameNameAsEach(PermanentSubject permanents, PlayerSubject owner) {
        return new SearchTargetLibraryEffect(new Fixed(1), null, LibrarySearchDestination.BATTLEFIELD_UNDER_SEARCHER,
                true, Subjects.you(), owner, new SearchParts.SameNameAsEach(permanents, false));
    }

    /** Target player's library, searched by {@code searchPlayer}. */
    public SearchTargetLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                                     boolean canFailToFind, PlayerSubject searchPlayer) {
        this(count, filter, destination, canFailToFind, searchPlayer, Subjects.targetPlayer());
    }

    /**
     * The same search of the library of the player {@code owner} names ("search that player's library"), who isn't
     * this effect's target unless {@code owner} declares it.
     */
    public SearchTargetLibraryEffect inLibraryOf(PlayerSubject owner) {
        return new SearchTargetLibraryEffect(count, filter, destination, canFailToFind, searchPlayer, owner, sameNameAsEach);
    }

    /** Dynamic-count search with the controller as the searcher. */
    public SearchTargetLibraryEffect(DynamicAmount count, CardPredicate filter,
                                     LibrarySearchDestination destination, boolean canFailToFind) {
        this(count, filter, destination, canFailToFind, Subjects.you());
    }

    /** Fixed-count search (Jester's Cap, Life's Finale, Bribery, Praetor's Grasp). */
    public SearchTargetLibraryEffect(int count, CardPredicate filter,
                                     LibrarySearchDestination destination, boolean canFailToFind) {
        this(new Fixed(count), filter, destination, canFailToFind, Subjects.you());
    }

    /** Fixed-count search with an explicitly chosen searcher (e.g. a target player searches their own library). */
    public SearchTargetLibraryEffect(int count, CardPredicate filter,
                                     LibrarySearchDestination destination, boolean canFailToFind,
                                     PlayerSubject searchPlayer) {
        this(new Fixed(count), filter, destination, canFailToFind, searchPlayer);
    }

    /**
     * The steps that follow this search: the reveal of what it found if it {@link #reveals}, the one that moves it (onto the battlefield "under your control", or
     * into its owner's hand, graveyard or exile), then the library's owner shuffles.
     */
    public List<CardEffect> followingSteps() {
        CardEffect move = switch (destination) {
            case HAND -> new PutCardsIntoHandEffect(Subjects.foundThisWay());
            case GRAVEYARD -> new PutCardsIntoGraveyardEffect(Subjects.foundThisWay());
            case EXILE -> ExileCardsEffect.cards(Subjects.foundThisWay());
            case BATTLEFIELD_UNDER_SEARCHER ->
                    new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay()).underControlOf(Subjects.you());
            default -> null;
        };
        if (move == null) {
            return List.of();
        }
        CardEffect shuffle = new ShuffleLibraryEffect(libraryOwner.declaresTarget()
                ? Subjects.targetPlayerDeclaredElsewhere() : libraryOwner);
        return reveals()
                ? List.of(new RevealCardsEffect(Subjects.foundThisWay(), searchPlayer), move, shuffle)
                : List.of(move, shuffle);
    }

    /** Whether the found cards are revealed: those with a stated quality put into a hand (CR 701.23e). */
    public boolean reveals() {
        return destination == LibrarySearchDestination.HAND && filter != null;
    }

    @Override
    public TargetSpec targetSpec() {
        return libraryOwner.declaresTarget() ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
    }
}
