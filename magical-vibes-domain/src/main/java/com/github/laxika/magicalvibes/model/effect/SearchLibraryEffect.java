package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.Zone;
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
import lombok.AccessLevel;
import lombok.With;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
 * {@code eachPlayer()} for "each player searches" (the count is worked out for each of them, as the player who controls
 * what it counts), {@code activePlayer()} for Oath of Lieges, {@code controllerOf(target())} for "its controller may search"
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
 * <p>Several searchers search in turn order, each search its own (CR 701.23i), and nothing moves or is revealed before the
 * last one is over; the steps then act on what all of them found together, each searcher putting their cards under their
 * own control and shuffling once (CR 608.2e). {@code instruction} is whether they have to search: a player who may
 * ({@link #mayChooseToSearch}) is asked before anything is shown, and one who doesn't search doesn't shuffle, and so is
 * one who may search the library "and/or" other zones ({@link #andOrIn}).
 * {@code onlyFinds} marks the search of one of them, or one of {@link SearchParts.OneForEach}, whose steps are behind
 * them all.
 *
 * <p>{@code parts} makes one search look for several cards one after another ({@link SearchParts}), {@code null} for one
 * description: {@link #withOthersTo} ("put one onto the battlefield tapped and the other into your hand", Cultivate),
 * {@link #andFor} ("a Forest card and a Plains card", Krosan Verge) and {@link #sameNameAsEach} ("for each creature you
 * control, ... a creature card with the same name", Doubling Chant). The steps move what all parts found together.
 * {@code otherZones} are searched together with the library: "search your library and graveyard"
 * ({@link #inLibraryAndGraveyard}), "search your graveyard, hand, and library" ({@link #inGraveyardHandAndLibrary}),
 * "search your library and/or graveyard" ({@link #andOrIn}).
 *
 * <p>Replaced the {@code SearchLibraryFor*} family (to-hand tutors, by-name searches, to-top,
 * creature-to-battlefield with MV/colour/subtype constraints, card-types-to-battlefield, basic lands to the battlefield
 * and the hand, a card to the hand and one to the graveyard, a card of each subtype, a card for each permanent's name).
 */
@With(AccessLevel.PRIVATE)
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
        boolean continuesPreviousSearch,
        SearchParts parts,
        List<Zone> otherZones,
        Instruction instruction,
        boolean onlyFinds
) implements CardEffect {

    /** Whether the searcher searches. */
    public enum Instruction {
        /** "Search your library". */
        MUST_SEARCH,
        /** "You may search your library": asked as the effect is applied, of a player who can search. */
        MAY_SEARCH,
        /** A player who may search chose to. */
        CHOSE_TO_SEARCH,
        /** "Search your library and/or graveyard": whether the library is searched too is asked as the effect is applied. */
        ASKS_FOR_LIBRARY,
        /** The library is one of the zones the searcher chose. */
        WITH_LIBRARY,
        /** Only the other zones are searched: the searcher left the library out, or can't search it. */
        WITHOUT_LIBRARY;

        /** Whether the searcher is asked before the search is made. */
        public boolean asks() {
            return this == MAY_SEARCH || this == ASKS_FOR_LIBRARY;
        }
    }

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

    /** Between which places a search can split what it finds ({@link SearchParts.FirstTo}). */
    private static final Set<LibrarySearchDestination> SPLIT_DESTINATIONS = Set.of(
            LibrarySearchDestination.HAND,
            LibrarySearchDestination.GRAVEYARD,
            LibrarySearchDestination.BATTLEFIELD,
            LibrarySearchDestination.BATTLEFIELD_TAPPED);

    public SearchLibraryEffect {
        if (!DESTINATIONS.contains(destination)) {
            throw new IllegalArgumentException("A library search does not put cards there: " + destination);
        }
        Objects.requireNonNull(searchPlayer, "searchPlayer");
        Objects.requireNonNull(together, "together");
        Objects.requireNonNull(instruction, "instruction");
        if (parts instanceof SearchParts.FirstTo(int first, LibrarySearchDestination others)
                && !SPLIT_DESTINATIONS.containsAll(List.of(destination, others))) {
            throw new IllegalArgumentException("A search does not split its cards between " + destination + " and " + others);
        }
    }

    /** The controller's search of these cards with a mana-value bound, then a shuffle. */
    private SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                                ManaValueBound manaValueBound, Together together, int castFromGraveyardCount) {
        this(count, filter, destination, manaValueBound, null, together, castFromGraveyardCount, Subjects.you(), true,
                0, false, false, null, List.of(), Instruction.MUST_SEARCH, false);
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
                shuffleAfterSelection, 0, false, false, null, List.of(), Instruction.MUST_SEARCH, false);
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
        this(count, filter, destination, null, null, Together.ANYTHING, 1, searchPlayer, true, 0, false, false, null,
                List.of(), Instruction.MUST_SEARCH, false);
    }

    /** Unrestricted search for any number of cards up to the supplied count, without revealing them. */
    public static SearchLibraryEffect upToCountToHand(DynamicAmount count) {
        return new SearchLibraryEffect(count, null, LibrarySearchDestination.HAND, null, null, Together.ANYTHING, 1,
                Subjects.you(), true, 0, true, false, null, List.of(), Instruction.MUST_SEARCH, false);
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
                Together.ANYTHING, 1, Subjects.you(), true, 3, false, false, null, List.of(),
                Instruction.MUST_SEARCH, false);
    }

    /**
     * The same search made by {@code searcher} in their own library ("its controller may search their library",
     * {@code controllerOf(target())} after a removal step).
     */
    public SearchLibraryEffect searchedBy(PlayerSubject searcher) {
        return withSearchPlayer(searcher);
    }

    /**
     * The same tutor without its own shuffle, for a multi-part search whose last part shuffles once
     * (Shard Convergence's "then shuffle" follows all four picks), or one whose shuffle follows other steps.
     */
    public SearchLibraryEffect withoutShuffle() {
        return withShuffleAfterSelection(false);
    }

    /** The same search for cards that share a land type ("up to two basic land cards that share a land type"). */
    public SearchLibraryEffect sharingLandType() {
        return withTogether(Together.SHARED_LAND_TYPE);
    }

    /** The same search for cards with different powers ("up to four creature cards with different powers"). */
    public SearchLibraryEffect withDifferentPowers() {
        return withTogether(Together.DIFFERENT_POWERS);
    }

    /** The same search for cards with total mana value {@code totalManaValue} or less. */
    public SearchLibraryEffect withTotalManaValueAtMost(int totalManaValue) {
        return withTotalManaValueBound(totalManaValue);
    }

    /**
     * The same tutor, flagged as the second half of one search ("an instant card and/or a sorcery card"):
     * it still looks through the library again but is not a separate search for "whenever a player
     * searches their library" triggers.
     */
    public SearchLibraryEffect asContinuationOfPreviousSearch() {
        return withContinuesPreviousSearch(true);
    }

    /**
     * The same search with only the first card it finds going to its destination and the others to {@code others}: "put
     * one onto the battlefield tapped and the other into your hand".
     */
    public SearchLibraryEffect withOthersTo(LibrarySearchDestination others) {
        return withFirstTo(1, others);
    }

    /** "Put [the first {@code first}] of them onto the battlefield tapped and the other into your hand". */
    public SearchLibraryEffect withFirstTo(int first, LibrarySearchDestination others) {
        return withParts(new SearchParts.FirstTo(first, others));
    }

    /** The same search for one more card for each of {@code filters}: "a Forest card and a Plains card". */
    public SearchLibraryEffect andFor(CardPredicate... filters) {
        return withParts(new SearchParts.AndFor(List.of(filters)));
    }

    /**
     * "For each of [permanents], [you may] search your library for a [filter] card with the same name as that permanent.
     * Put those cards onto the battlefield, then shuffle."
     */
    public static SearchLibraryEffect sameNameAsEach(PermanentSubject permanents, boolean optional,
                                                     CardPredicate filter, LibrarySearchDestination destination) {
        return new SearchLibraryEffect(filter, destination)
                .withParts(new SearchParts.SameNameAsEach(permanents, optional));
    }

    /**
     * "Search your library and graveyard for ...": the searcher's graveyard is searched too, also when the library can't
     * be, and a card it holds that a part of the search is for has to be found, unless that part finds one in the library
     * (CR 701.23b).
     */
    public SearchLibraryEffect inLibraryAndGraveyard() {
        return withOtherZones(List.of(Zone.GRAVEYARD));
    }

    /**
     * "Search your graveyard, hand, and library for ...": as {@link #inLibraryAndGraveyard}, and in the searcher's hand,
     * a hidden zone whose cards may be left unfound like the library's (CR 701.23b).
     */
    public SearchLibraryEffect inGraveyardHandAndLibrary() {
        return withOtherZones(List.of(Zone.GRAVEYARD, Zone.HAND));
    }

    /**
     * "[That player] may search their library ...", asked before the search. A "you may" that stands before a whole
     * sentence is a {@link MayEffect} around the search instead.
     */
    public SearchLibraryEffect mayChooseToSearch() {
        return withInstruction(Instruction.MAY_SEARCH);
    }

    /**
     * "Search your library and/or graveyard for ... If you search your library this way, shuffle": which of the zones are
     * searched is the searcher's choice (CR 701.23a), so whether the library is one of them is asked first, and only
     * while it can be searched (CR 608.2d). {@code others} need no question: with the library searched too, or a hand,
     * nothing has to be found, as the searcher could have left the graveyard out; on its own a card in a public zone has
     * to be (CR 701.23b). A search without the library is none of a library: no cost to search it, no shuffle, and nobody
     * else controls the searcher. {@code Zone.OUTSIDE_GAME} is "and/or outside the game".
     *
     * <p>A card that writes the steps behind the search itself ({@link #withoutShuffle}) ends them with
     * {@link ShuffleLibraryEffect#ifSearchedThisWay}.
     */
    public SearchLibraryEffect andOrIn(Zone... others) {
        return withOtherZones(List.of(others)).withInstruction(Instruction.ASKS_FOR_LIBRARY);
    }

    /** This search after a yes to the question before it ({@link Instruction#asks}). */
    public SearchLibraryEffect chosen() {
        return withInstruction(instruction == Instruction.ASKS_FOR_LIBRARY
                ? Instruction.WITH_LIBRARY : Instruction.CHOSE_TO_SEARCH);
    }

    /** What is left to do after a no to it: the search of the other zones, {@code null} for no search. */
    public SearchLibraryEffect declined() {
        return instruction == Instruction.ASKS_FOR_LIBRARY ? withInstruction(Instruction.WITHOUT_LIBRARY) : null;
    }

    /**
     * Whether a card in a public zone may be left unfound as one in a hidden zone may: "up to five", or the searcher
     * chose the zones and one of those searched is hidden, so leaving the public one out was open to them.
     */
    public boolean mayLeavePublicCards() {
        return optionalCount || parts == null && !count.equals(new Fixed(1))
                || instruction == Instruction.WITH_LIBRARY
                || instruction == Instruction.WITHOUT_LIBRARY && otherZones.contains(Zone.HAND);
    }

    /** "For each [of those], [search] for a [filter] card": {@code count} searches for one card ({@link SearchParts.OneForEach}). */
    public SearchLibraryEffect oneForEach() {
        return withParts(new SearchParts.OneForEach());
    }

    /** One pick of {@link #oneForEach}: all of them are one search (CR 701.23h). */
    public SearchLibraryEffect oneOfThem() {
        return withParts(null).withCount(new Fixed(1)).withContinuesPreviousSearch(true).withOnlyFinds(true);
    }

    /** The search one of several searchers makes in their run, as "that player". */
    public SearchLibraryEffect inEachRun() {
        return withSearchPlayer(Subjects.triggeringPlayer()).withOnlyFinds(true);
    }

    /**
     * The steps that follow this search: the reveal of what it found if it {@link #reveals}, the one that moves it, then
     * the searcher's shuffle, or for a card put on top of the library the shuffle first (CR 701.24b).
     */
    public List<CardEffect> followingSteps() {
        if (onlyFinds) {
            return List.of();
        }
        CardSubject found = Subjects.foundThisWay();
        List<CardEffect> steps = new ArrayList<>();
        if (reveals()) {
            steps.add(new RevealCardsEffect(found));
        }
        if (parts instanceof SearchParts.FirstTo(int first, LibrarySearchDestination others)) {
            // The others leave first: a card that can't go to the first place stays in the library, never with them.
            steps.add(movesTo(others, Subjects.except(found, Subjects.topOf(found, first))));
        }
        CardEffect move = movesTo(destination, found);
        if (move != null) {
            steps.add(move);
        }
        if (shuffleAfterSelection) {
            steps.add(destination == LibrarySearchDestination.TOP_OF_LIBRARY ? steps.size() - 1 : steps.size(),
                    new ShuffleLibraryEffect(searcher()));
        }
        return steps;
    }

    /**
     * Who shuffles, whoever the search's subject would name by then (CR 608.2h), and nobody when the library was left
     * out of the search.
     */
    private PlayerSubject searcher() {
        return searchPlayer instanceof PlayerSubject.You && (instruction == Instruction.MUST_SEARCH
                || instruction == Instruction.CHOSE_TO_SEARCH) ? Subjects.you() : Subjects.playersThisWay(StepKind.SEARCH);
    }

    /** The step that puts {@code cards} to {@code place}, {@code null} for a search that leaves them in the library. */
    private CardEffect movesTo(LibrarySearchDestination place, CardSubject cards) {
        return switch (place) {
            case HAND -> new PutCardsIntoHandEffect(cards);
            case GRAVEYARD -> new PutCardsIntoGraveyardEffect(cards);
            case EXILE -> ExileCardsEffect.cards(cards);
            case EXILE_IMPRINT -> ExileCardsEffect.cards(cards).imprintingOnSource();
            case EXILE_WITH_SOURCE -> ExileCardsEffect.cardsWithSource(cards);
            case TOP_OF_LIBRARY -> PutCardsIntoLibraryEffect.onTop(cards);
            case BATTLEFIELD, BATTLEFIELD_TAPPED -> {
                var put = new PutCardsOntoBattlefieldEffect(cards, place == LibrarySearchDestination.BATTLEFIELD_TAPPED);
                // A card in a library is its searcher's own, and is put there by them.
                yield searchPlayer instanceof PlayerSubject.You ? put : put.underControlOf(Subjects.ownersOf(cards));
            }
            default -> null;
        };
    }

    /**
     * Whether the found cards are revealed: "reveal it" is part of a search for a card with a
     * {@link #statesQuality stated quality} that puts it where the others couldn't see that it has it (CR 701.23e),
     * and of one that splits its cards between two places.
     */
    public boolean reveals() {
        return statesQuality()
                && (parts instanceof SearchParts.FirstTo
                || destination == LibrarySearchDestination.HAND
                || destination == LibrarySearchDestination.TOP_OF_LIBRARY
                || destination == LibrarySearchDestination.REVEAL_ONLY);
    }

    /**
     * Whether the search is for cards with a stated quality, "cards with different names" and "a card with the same name
     * as that permanent" included, so some or all of them may be left unfound (CR 701.23b).
     */
    public boolean statesQuality() {
        return filter != null || manaValueBound != null || totalManaValueBound != null || together != Together.ANYTHING
                || parts instanceof SearchParts.SameNameAsEach;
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
