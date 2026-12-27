package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.SearchLimits.Together;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardCouldEnchantPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithPermanentsPredicate;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Search your library for up to {@code count} cards matching {@code filter} and move them to
 * {@code destination} (hand, graveyard, exile, battlefield, battlefield tapped, or top of library),
 * then shuffle.
 *
 * <p>A {@code null} filter is an unrestricted search (any card): the cards are not revealed and the
 * search cannot fail to find unless {@code optionalCount} permits choosing fewer cards. A non-null
 * filter restricts the search: the chosen cards are revealed
 * ({@link #reveals()}: for the {@code HAND}, {@code TOP_OF_LIBRARY} and {@code REVEAL_ONLY} destinations) and the
 * search may fail to find. The prompt and log text are derived from the filter (via
 * {@code CardPredicateUtils.describeFilter}).
 *
 * <p>{@code manaValueBound} adds a dynamic mana-value constraint (see {@link ManaValueBound});
 * {@code null} means none. {@code castFromGraveyardCount} overrides {@code count} when the producing
 * spell was cast from a graveyard (flashback) — see Increasing Ambition (1 normally, 2 from a
 * graveyard).
 *
 * <p>{@code totalManaValueBound} bounds all cards found taken together ("with total mana value 6 or less", Protean
 * Hulk), {@code null} for no bound, and {@code together} says what they have in common or apart ("with different names",
 * "that share a land type").
 *
 * <p>{@code searchPlayer} is the player who searches their own library: {@code you()} by default,
 * {@code activePlayer()} for Oath of Lieges, {@code controllerOf(target())} for "its controller may search"
 * after a removal, {@code controllerOf(triggering())} for "that creature's controller", and
 * {@code targetPlayer()} (which declares the player target) for "target player searches".
 * {@code shuffleAfterSelection} is "then shuffle", after the found cards are moved. Set it to false when a later effect
 * must resolve before the shuffle.
 * {@code topLibraryFractionDenominator} restricts the search to the top ceiling(size / denominator)
 * cards of the library when positive.
 *
 * <p>The search only finds: the cards stay in the library, and the ordinary steps {@link #followingSteps} names, which
 * its handler adds behind it as it begins, move them together and shuffle. "Search, reveal it, put it into your hand,
 * then shuffle" shuffles last; "then shuffle and put that card on top" shuffles first, and the found card isn't part of
 * that shuffle (CR 701.24b). What the put step did is read from it by the steps after it: a card put onto the
 * battlefield is {@code Subjects.returnedThisResolution()}, one put into a hand {@code Subjects.cardsThisWay(RETURN)}, one
 * exiled {@code cardsThisWay(EXILE)}, one put into a graveyard {@code cardsThisWay(PUT_INTO_GRAVEYARD)}. A sentence
 * that moves the card another way or does something before the shuffle ("with a stun counter on it", "attach it to a
 * creature you control, then shuffle", "exile it face down") is a {@code KEEP_IN_LIBRARY} search {@link #withoutShuffle}
 * and those steps written on the card.
 *
 * <p>The search is a step: it records {@code StepKind.SEARCH}, who searches as it begins and then the cards it found in
 * the library, so "if you do", "that many", "its mana value" and, until a step moves it, "that card" are later steps
 * ({@code HappenedThisWay.searched()}, {@code AmountThisWay(SEARCH)}, {@code Subjects.foundThisWay()}). A card
 * Opposition Agent exiles instead is not found this way (its ruling: such an effect can't see it in exile).
 * {@code REVEAL_ONLY} has no put step and reveals the found card when the search states a quality, for a later step to
 * move ("If you reveal a card named X this way, put it onto the battlefield. Otherwise, put that card into your
 * hand"); {@code KEEP_IN_LIBRARY} has none and doesn't reveal it, for "put it onto the battlefield attached to [it]",
 * where a card that can't be attached stays hidden in the library (CR 303.4g); {@code EXILE_IMPRINT} exiles it imprinted
 * on the source permanent. The filter's {@code CardSharesNameWithPermanentsPredicate} and
 * {@code CardCouldEnchantPredicate} are bound to what their subjects name as the search begins.
 *
 * <p>Replaced the {@code SearchLibraryFor*} family (to-hand tutors, by-name searches, to-top,
 * creature-to-battlefield with MV/colour/subtype constraints, and card-types-to-battlefield).
 */
public record SearchLibraryEffect(
        DynamicAmount count,
        CardPredicate filter,
        LibrarySearchDestination destination,
        ManaValueBound manaValueBound,
        Integer totalManaValueBound,
        Together together,
        int castFromGraveyardCount,
        PlayerSubject searchPlayer,
        boolean shuffleAfterSelection,
        int topLibraryFractionDenominator,
        boolean optionalCount,
        boolean continuesPreviousSearch
) implements CardEffect {

    /** Where a search can put what it finds: each has its steps in {@link #followingSteps}. */
    private static final Set<LibrarySearchDestination> DESTINATIONS = Set.of(
            LibrarySearchDestination.HAND,
            LibrarySearchDestination.GRAVEYARD,
            LibrarySearchDestination.EXILE,
            LibrarySearchDestination.EXILE_IMPRINT,
            LibrarySearchDestination.EXILE_WITH_SOURCE,
            LibrarySearchDestination.TOP_OF_LIBRARY,
            LibrarySearchDestination.BATTLEFIELD,
            LibrarySearchDestination.BATTLEFIELD_TAPPED,
            LibrarySearchDestination.REVEAL_ONLY,
            LibrarySearchDestination.KEEP_IN_LIBRARY);

    public SearchLibraryEffect {
        if (!DESTINATIONS.contains(destination)) {
            throw new IllegalArgumentException("A library search does not put cards there: " + destination);
        }
        Objects.requireNonNull(searchPlayer, "searchPlayer");
        Objects.requireNonNull(together, "together");
    }

    /** The controller's search of these cards with a mana-value bound, then a shuffle. */
    private SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                                ManaValueBound manaValueBound, Together together, int castFromGraveyardCount) {
        this(count, filter, destination, manaValueBound, null, together, castFromGraveyardCount, Subjects.you(), true,
                0, false, false);
    }

    /** Unrestricted single-card tutor to hand (e.g. Diabolic Tutor). */
    public SearchLibraryEffect() {
        this(null);
    }

    /** Single card matching {@code filter} to hand (basic land, artifact, creature, …). */
    public SearchLibraryEffect(CardPredicate filter) {
        this(filter, LibrarySearchDestination.HAND);
    }

    /** Single card matching {@code filter} to the given destination. */
    public SearchLibraryEffect(CardPredicate filter, LibrarySearchDestination destination) {
        this(new Fixed(1), filter, destination);
    }

    /** Up to {@code count} cards matching {@code filter} to the given destination. */
    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination) {
        this(count, filter, destination, 1);
    }

    /** {@code count} cards, or {@code castFromGraveyardCount} when the spell was cast from a graveyard. */
    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               int castFromGraveyardCount) {
        this(count, filter, destination, null, Together.ANYTHING, castFromGraveyardCount);
    }

    /**
     * Tutor for {@code count} cards to hand normally, {@code castFromGraveyardCount} when cast from a
     * graveyard (flashback). A {@code null} filter is an unrestricted tutor (e.g. Increasing Ambition).
     */
    public SearchLibraryEffect(CardPredicate filter, int count, int castFromGraveyardCount) {
        this(new Fixed(count), filter, LibrarySearchDestination.HAND, castFromGraveyardCount);
    }

    /** Single card matching {@code filter} to the given destination with a dynamic mana-value bound. */
    public SearchLibraryEffect(CardPredicate filter, LibrarySearchDestination destination, ManaValueBound manaValueBound) {
        this(new Fixed(1), filter, destination, manaValueBound, Together.ANYTHING, 1);
    }

    /** Single card matching {@code filter} with a dynamic mana-value bound and configurable shuffling. */
    public SearchLibraryEffect(CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, boolean shuffleAfterSelection) {
        this(new Fixed(1), filter, destination, manaValueBound, null, Together.ANYTHING, 1, Subjects.you(),
                shuffleAfterSelection, 0, false, false);
    }

    /**
     * Up to {@code count} cards matching {@code filter} to {@code destination} with a mana-value bound
     * and optional distinct-names constraint (Uncage the Menagerie).
     */
    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, boolean requireDifferentNames) {
        this(count, filter, destination, manaValueBound,
                requireDifferentNames ? Together.DIFFERENT_NAMES : Together.ANYTHING, 1);
    }

    /** Up to {@code count} cards searched for by {@code searchPlayer} in their own library. */
    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               PlayerSubject searchPlayer) {
        this(count, filter, destination, null, null, Together.ANYTHING, 1, searchPlayer, true, 0, false, false);
    }

    /** Unrestricted search for any number of cards up to the supplied count, without revealing them. */
    public static SearchLibraryEffect upToCountToHand(DynamicAmount count) {
        return new SearchLibraryEffect(count, null, LibrarySearchDestination.HAND, null, null, Together.ANYTHING, 1,
                Subjects.you(), true, 0, true, false);
    }

    /**
     * "Search your library for any number of [filter] cards, exile them, then shuffle", the cards exiled with the source
     * permanent ("the cards exiled with this").
     */
    public static SearchLibraryEffect anyNumberExiledWithSource(CardPredicate filter) {
        return new SearchLibraryEffect(new CardsInLibrary(CountScope.CONTROLLER), filter,
                LibrarySearchDestination.EXILE_WITH_SOURCE);
    }

    /** "Search your library for any number of [filter] cards, reveal them, then shuffle and put them on top in any order." */
    public static SearchLibraryEffect anyNumberOnTop(CardPredicate filter) {
        return new SearchLibraryEffect(new CardsInLibrary(CountScope.CONTROLLER), filter,
                LibrarySearchDestination.TOP_OF_LIBRARY);
    }

    /** Unrestricted single-card tutor that leaves the library shuffle to a later effect. */
    public static SearchLibraryEffect withDeferredShuffle() {
        return new SearchLibraryEffect().withoutShuffle();
    }

    /** Single-card unrestricted search limited to the top third of the library. */
    public static SearchLibraryEffect topThirdOfLibraryToHand() {
        return new SearchLibraryEffect(new Fixed(1), null, LibrarySearchDestination.HAND, null, null,
                Together.ANYTHING, 1, Subjects.you(), true, 3, false, false);
    }

    /**
     * The same search made by {@code searcher} in their own library ("its controller may search their library",
     * {@code controllerOf(target())} after a removal step).
     */
    public SearchLibraryEffect searchedBy(PlayerSubject searcher) {
        return new SearchLibraryEffect(count, filter, destination, manaValueBound, totalManaValueBound, together,
                castFromGraveyardCount, searcher, shuffleAfterSelection, topLibraryFractionDenominator, optionalCount, continuesPreviousSearch);
    }

    /**
     * The same tutor without its own shuffle, for a multi-part search whose last part shuffles once
     * (Shard Convergence's "then shuffle" follows all four picks), or one whose shuffle follows other steps.
     */
    public SearchLibraryEffect withoutShuffle() {
        return new SearchLibraryEffect(count, filter, destination, manaValueBound, totalManaValueBound, together,
                castFromGraveyardCount, searchPlayer, false, topLibraryFractionDenominator,
                optionalCount, continuesPreviousSearch);
    }

    /** The same search for cards that share a land type ("up to two basic land cards that share a land type"). */
    public SearchLibraryEffect sharingLandType() {
        return new SearchLibraryEffect(count, filter, destination, manaValueBound, totalManaValueBound,
                Together.SHARED_LAND_TYPE, castFromGraveyardCount, searchPlayer, shuffleAfterSelection,
                topLibraryFractionDenominator, optionalCount, continuesPreviousSearch);
    }

    /** The same search for cards with total mana value {@code totalManaValue} or less. */
    public SearchLibraryEffect withTotalManaValueAtMost(int totalManaValue) {
        return new SearchLibraryEffect(count, filter, destination, manaValueBound, totalManaValue, together,
                castFromGraveyardCount, searchPlayer, shuffleAfterSelection, topLibraryFractionDenominator, optionalCount, continuesPreviousSearch);
    }

    /**
     * The same tutor, flagged as the second half of one search ("an instant card and/or a sorcery card"):
     * it still looks through the library again but is not a separate search for "whenever a player
     * searches their library" triggers.
     */
    public SearchLibraryEffect asContinuationOfPreviousSearch() {
        return new SearchLibraryEffect(count, filter, destination, manaValueBound, totalManaValueBound, together,
                castFromGraveyardCount, searchPlayer, shuffleAfterSelection, topLibraryFractionDenominator, optionalCount, true);
    }

    /**
     * The steps that follow this search: the one that moves what it found, then the searcher's shuffle, or for a card put
     * on top of the library the shuffle first (CR 701.24b).
     */
    public List<CardEffect> followingSteps() {
        // The searcher puts the card there and shuffles, whoever the subject would name by then (CR 608.2h).
        PlayerSubject searcher = searchPlayer instanceof PlayerSubject.You
                ? Subjects.you() : Subjects.playersThisWay(StepKind.SEARCH);
        CardEffect move = switch (destination) {
            case HAND -> new PutCardsIntoHandEffect(Subjects.foundThisWay());
            case GRAVEYARD -> new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.foundThisWay());
            case EXILE -> ExileCardsEffect.cards(Subjects.foundThisWay());
            case EXILE_IMPRINT -> ExileCardsEffect.cards(Subjects.foundThisWay()).imprintingOnSource();
            case EXILE_WITH_SOURCE -> ExileCardsEffect.cardsWithSource(Subjects.foundThisWay());
            case TOP_OF_LIBRARY -> PutCardsIntoLibraryEffect.onTop(Subjects.foundThisWay());
            case BATTLEFIELD, BATTLEFIELD_TAPPED -> {
                var put = new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay(),
                        destination == LibrarySearchDestination.BATTLEFIELD_TAPPED);
                yield searchPlayer instanceof PlayerSubject.You ? put : put.underControlOf(searcher);
            }
            default -> null;
        };
        CardEffect shuffle = shuffleAfterSelection ? new ShuffleLibraryEffect(searcher) : null;
        return Stream.of(destination == LibrarySearchDestination.TOP_OF_LIBRARY ? shuffle : move,
                        destination == LibrarySearchDestination.TOP_OF_LIBRARY ? move : shuffle)
                .filter(Objects::nonNull).toList();
    }

    /**
     * Whether the found cards are revealed: "reveal it" is part of a search for a card with a stated quality that puts it
     * where the others couldn't see that it has it (CR 701.23e).
     */
    public boolean reveals() {
        return (filter != null || manaValueBound != null || totalManaValueBound != null)
                && (destination == LibrarySearchDestination.HAND
                || destination == LibrarySearchDestination.TOP_OF_LIBRARY
                || destination == LibrarySearchDestination.REVEAL_ONLY);
    }

    /**
     * The player target of "target player searches", else the permanent target a filter reads ("cards with the same
     * name as target creature", Pack Hunt): only a target subject declares it, so declaration and the bound filter
     * can't disagree; the card's target filter narrows it.
     */
    @Override
    public TargetSpec targetSpec() {
        if (searchPlayer.declaresTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        if (readsTargetPermanent(filter)) {
            return TargetSpec.benign(TargetPredicates.permanent());
        }
        return TargetSpec.NONE;
    }

    /** Whether a part of {@code filter} is about the permanents a target subject names. */
    private static boolean readsTargetPermanent(CardPredicate filter) {
        return switch (filter) {
            case null -> false;
            case CardSharesNameWithPermanentsPredicate shares -> shares.permanents().declaresTarget();
            case CardSharesCreatureTypeWithPermanentsPredicate shares -> shares.permanents().declaresTarget();
            case CardSharesCardTypeWithPermanentsPredicate shares -> shares.permanents().declaresTarget();
            case com.github.laxika.magicalvibes.model.filter.CardSharesColorWithPermanentsPredicate shares ->
                    shares.permanents().declaresTarget();
            case CardCouldEnchantPredicate couldEnchant -> couldEnchant.permanents().declaresTarget();
            case CardAllOfPredicate all -> all.predicates().stream().anyMatch(SearchLibraryEffect::readsTargetPermanent);
            case CardAnyOfPredicate any -> any.predicates().stream().anyMatch(SearchLibraryEffect::readsTargetPermanent);
            case CardNotPredicate not -> readsTargetPermanent(not.predicate());
            default -> false;
        };
    }
}
