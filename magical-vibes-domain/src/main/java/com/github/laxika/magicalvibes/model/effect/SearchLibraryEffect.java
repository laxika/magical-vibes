package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.FixedIfTargetPlayerControlsMoreLands;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardCouldEnchantPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithPermanentsPredicate;

/**
 * Search your library for up to {@code count} cards matching {@code filter} and move them to
 * {@code destination} (hand, hand or graveyard, battlefield, battlefield tapped, or top of library),
 * then shuffle.
 *
 * <p>A {@code null} filter is an unrestricted search (any card): the cards are not revealed and the
 * search cannot fail to find unless {@code optionalCount} permits choosing fewer cards. A non-null
 * filter restricts the search: the chosen cards are revealed
 * (for {@code HAND}, {@code HAND_OR_GRAVEYARD}, or {@code TOP_OF_LIBRARY} destinations) and the
 * search may fail to find. The prompt and log text are derived from the filter (via
 * {@code CardPredicateUtils.describeFilter}).
 *
 * <p>{@code manaValueBound} adds a dynamic mana-value constraint (see {@link ManaValueBound});
 * {@code null} means none. {@code castFromGraveyardCount} overrides {@code count} when the producing
 * spell was cast from a graveyard (flashback) — see Increasing Ambition (1 normally, 2 from a
 * graveyard). {@code requireDifferentNames} (Uncage the Menagerie) excludes cards whose names match
 * an already-chosen pick for the same search.
 *
 * <p>{@code grantHaste}, {@code exileAtEndStep}, and {@code returnToHandAtEndStep} apply to battlefield
 * destinations only: the found permanent gains haste, and/or is exiled or returned to its owner's
 * hand at the beginning of the next end step (Zirilan of the Claw, Nahiri, the Harbinger).
 * {@code animateFound} likewise applies to battlefield destinations only: every permanent the search
 * put onto the battlefield is animated by that {@link AnimatePermanentsEffect} as it enters (Nissa,
 * Worldwaker's "those lands become 4/4 Elemental creatures with trample").
 * {@code battlefieldCounter} optionally puts one counter on each permanent the search puts onto the
 * battlefield, before its enters-the-battlefield triggers are processed.
 * {@code searchPlayer} is the player who searches their own library: {@code you()} by default,
 * {@code activePlayer()} for Oath of Lieges, {@code controllerOf(target())} for "its controller may search"
 * after a removal, {@code controllerOf(triggering())} for "that creature's controller", and
 * {@code targetPlayer()} (which declares the player target) for "target player searches".
 * {@code shuffleAfterSelection} controls whether the search interaction shuffles immediately after
 * the selected card is moved. Set it to false when a later effect must resolve before the shuffle.
 * {@code battlefieldIfOpponentControlsMoreLands} lets a single selected hand-search card be put
 * onto the battlefield tapped instead when an opponent controls more lands than the searcher.
 * {@code topLibraryFractionDenominator} restricts the search to the top ceiling(size / denominator)
 * cards of the library when positive.
 *
 * <p>The search is a step: it records {@code StepKind.SEARCH}, nothing as it begins and each card it finds as that
 * pick is answered, with the zone the card goes to, so "if you do", "that many", "its mana value" and "that card" are
 * later steps ({@code HappenedThisWay.searched()}, {@code AmountThisWay(SEARCH)}, {@code Subjects.foundThisWay()}). A card
 * Opposition Agent exiles instead is not found this way (its ruling: such an effect can't see it in exile).
 * {@code REVEAL_ONLY} keeps the found card in the library (revealed when the search states a quality) for a later step
 * to move ("If you reveal a card named X this way, put it onto the battlefield. Otherwise, put that card into your
 * hand"); {@code KEEP_IN_LIBRARY} keeps it there unrevealed, for "put it onto the battlefield attached to [it]", where a
 * card that can't be attached stays hidden in the library (CR 303.4g); {@code EXILE_IMPRINT} exiles it imprinted on the
 * source permanent. The filter's {@code CardSharesNameWithPermanentsPredicate} and {@code CardCouldEnchantPredicate} are
 * bound to what their subjects name as the search begins.
 *
 * <p>Replaced the {@code SearchLibraryFor*} family (to-hand tutors, by-name searches, to-top,
 * creature-to-battlefield with MV/colour/subtype constraints, and card-types-to-battlefield).
 */
public record SearchLibraryEffect(
        DynamicAmount count,
        CardPredicate filter,
        LibrarySearchDestination destination,
        ManaValueBound manaValueBound,
        int castFromGraveyardCount,
        boolean requireDifferentNames,
        boolean grantHaste,
        boolean exileAtEndStep,
        boolean returnToHandAtEndStep,
        AnimatePermanentsEffect animateFound,
        PlayerSubject searchPlayer,
        boolean battlefieldIfChosenBeholdType,
        boolean shuffleAfterSelection,
        CounterType battlefieldCounter,
        EnterWithCountersEffect enterWithCounters,
        int topLibraryPosition,
        boolean battlefieldIfOpponentControlsMoreLands,
        int topLibraryFractionDenominator,
        boolean optionalCount,
        boolean continuesPreviousSearch
) implements CardEffect {

    public SearchLibraryEffect {
        if (searchPlayer == null) {
            throw new IllegalArgumentException("SearchLibraryEffect requires a searching player");
        }
    }

    /**
     * The same search made by {@code searcher} in their own library ("its controller may search their library",
     * {@code controllerOf(target())} after a removal step).
     */
    public SearchLibraryEffect searchedBy(PlayerSubject searcher) {
        return new SearchLibraryEffect(count, filter, destination, manaValueBound, castFromGraveyardCount,
                requireDifferentNames, grantHaste, exileAtEndStep, returnToHandAtEndStep, animateFound,
                searcher, battlefieldIfChosenBeholdType, shuffleAfterSelection,
                battlefieldCounter, enterWithCounters, topLibraryPosition,
                battlefieldIfOpponentControlsMoreLands, topLibraryFractionDenominator, optionalCount,
                continuesPreviousSearch);
    }

    /**
     * The same tutor without its own shuffle, for a multi-part search whose last part shuffles once
     * (Shard Convergence's "then shuffle" follows all four picks).
     */
    public SearchLibraryEffect withoutShuffle() {
        return new SearchLibraryEffect(count, filter, destination, manaValueBound, castFromGraveyardCount,
                requireDifferentNames, grantHaste, exileAtEndStep, returnToHandAtEndStep, animateFound,
                searchPlayer, battlefieldIfChosenBeholdType, false,
                battlefieldCounter, enterWithCounters, topLibraryPosition,
                battlefieldIfOpponentControlsMoreLands, topLibraryFractionDenominator, optionalCount,
                continuesPreviousSearch);
    }

    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, int castFromGraveyardCount,
                               boolean requireDifferentNames, boolean grantHaste, boolean exileAtEndStep,
                               boolean returnToHandAtEndStep, AnimatePermanentsEffect animateFound,
                               PlayerSubject searchPlayer,
                               boolean battlefieldIfChosenBeholdType, boolean shuffleAfterSelection,
                               CounterType battlefieldCounter, EnterWithCountersEffect enterWithCounters,
                               int topLibraryPosition, boolean battlefieldIfOpponentControlsMoreLands,
                               int topLibraryFractionDenominator, boolean optionalCount) {
        this(count, filter, destination, manaValueBound, castFromGraveyardCount, requireDifferentNames,
                grantHaste, exileAtEndStep, returnToHandAtEndStep, animateFound, searchPlayer, battlefieldIfChosenBeholdType, shuffleAfterSelection,
                battlefieldCounter, enterWithCounters, topLibraryPosition,
                battlefieldIfOpponentControlsMoreLands, topLibraryFractionDenominator, optionalCount, false);
    }

    /**
     * The same tutor, flagged as the second half of one search ("an instant card and/or a sorcery card"):
     * it still looks through the library again but is not a separate search for "whenever a player
     * searches their library" triggers.
     */
    public SearchLibraryEffect asContinuationOfPreviousSearch() {
        return new SearchLibraryEffect(count, filter, destination, manaValueBound, castFromGraveyardCount,
                requireDifferentNames, grantHaste, exileAtEndStep, returnToHandAtEndStep, animateFound,
                searchPlayer, battlefieldIfChosenBeholdType, shuffleAfterSelection,
                battlefieldCounter, enterWithCounters, topLibraryPosition,
                battlefieldIfOpponentControlsMoreLands, topLibraryFractionDenominator, optionalCount, true);
    }

    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, int castFromGraveyardCount,
                               boolean requireDifferentNames, boolean grantHaste, boolean exileAtEndStep,
                               boolean returnToHandAtEndStep, AnimatePermanentsEffect animateFound,
                               PlayerSubject searchPlayer,
                               boolean battlefieldIfChosenBeholdType, boolean shuffleAfterSelection,
                               CounterType battlefieldCounter, EnterWithCountersEffect enterWithCounters,
                               int topLibraryPosition, boolean battlefieldIfOpponentControlsMoreLands,
                               int topLibraryFractionDenominator) {
        this(count, filter, destination, manaValueBound, castFromGraveyardCount, requireDifferentNames,
                grantHaste, exileAtEndStep, returnToHandAtEndStep, animateFound, searchPlayer, battlefieldIfChosenBeholdType, shuffleAfterSelection,
                battlefieldCounter, enterWithCounters, topLibraryPosition,
                battlefieldIfOpponentControlsMoreLands, topLibraryFractionDenominator, false);
    }

    /** Unrestricted search for any number of cards up to the supplied count, without revealing them. */
    public static SearchLibraryEffect upToCountToHand(DynamicAmount count) {
        return new SearchLibraryEffect(count, null, LibrarySearchDestination.HAND, null, 1,
                false, false, false, false, null, Subjects.you(), false,
                true, null, null, 0, false, 0, true);
    }

    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, int castFromGraveyardCount,
                               boolean requireDifferentNames, boolean grantHaste, boolean exileAtEndStep,
                               boolean returnToHandAtEndStep, AnimatePermanentsEffect animateFound,
                               PlayerSubject searchPlayer,
                               boolean battlefieldIfChosenBeholdType, boolean shuffleAfterSelection,
                               CounterType battlefieldCounter, EnterWithCountersEffect enterWithCounters,
                               int topLibraryPosition, boolean battlefieldIfOpponentControlsMoreLands) {
        this(count, filter, destination, manaValueBound, castFromGraveyardCount, requireDifferentNames,
                grantHaste, exileAtEndStep, returnToHandAtEndStep, animateFound, searchPlayer, battlefieldIfChosenBeholdType, shuffleAfterSelection,
                battlefieldCounter, enterWithCounters, topLibraryPosition,
                battlefieldIfOpponentControlsMoreLands, 0);
    }

    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, int castFromGraveyardCount,
                               boolean requireDifferentNames, boolean grantHaste, boolean exileAtEndStep,
                               boolean returnToHandAtEndStep, AnimatePermanentsEffect animateFound,
                               PlayerSubject searchPlayer,
                               boolean battlefieldIfChosenBeholdType, boolean shuffleAfterSelection,
                               CounterType battlefieldCounter, EnterWithCountersEffect enterWithCounters,
                               int topLibraryPosition) {
        this(count, filter, destination, manaValueBound, castFromGraveyardCount, requireDifferentNames,
                grantHaste, exileAtEndStep, returnToHandAtEndStep, animateFound, searchPlayer, battlefieldIfChosenBeholdType, shuffleAfterSelection,
                battlefieldCounter, enterWithCounters, topLibraryPosition, false, 0);
    }

    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, int castFromGraveyardCount,
                               boolean requireDifferentNames, boolean grantHaste, boolean exileAtEndStep,
                               boolean returnToHandAtEndStep, AnimatePermanentsEffect animateFound,
                               PlayerSubject searchPlayer,
                               boolean battlefieldIfChosenBeholdType, boolean shuffleAfterSelection,
                               CounterType battlefieldCounter) {
        this(count, filter, destination, manaValueBound, castFromGraveyardCount, requireDifferentNames,
                grantHaste, exileAtEndStep, returnToHandAtEndStep, animateFound, searchPlayer, battlefieldIfChosenBeholdType, shuffleAfterSelection,
                battlefieldCounter, null, 0);
    }

    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, int castFromGraveyardCount,
                               boolean requireDifferentNames, boolean grantHaste, boolean exileAtEndStep,
                               boolean returnToHandAtEndStep, AnimatePermanentsEffect animateFound,
                               PlayerSubject searchPlayer,
                               boolean battlefieldIfChosenBeholdType, boolean shuffleAfterSelection) {
        this(count, filter, destination, manaValueBound, castFromGraveyardCount, requireDifferentNames,
                grantHaste, exileAtEndStep, returnToHandAtEndStep, animateFound, searchPlayer, battlefieldIfChosenBeholdType, shuffleAfterSelection, null, null, 0);
    }

    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, int castFromGraveyardCount,
                               boolean requireDifferentNames, boolean grantHaste, boolean exileAtEndStep,
                               AnimatePermanentsEffect animateFound) {
        this(count, filter, destination, manaValueBound, castFromGraveyardCount, requireDifferentNames,
                grantHaste, exileAtEndStep, false, animateFound, Subjects.you(), false, true,
                null, null, 0);
    }

    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, int castFromGraveyardCount,
                               boolean requireDifferentNames, boolean grantHaste, boolean exileAtEndStep,
                               AnimatePermanentsEffect animateFound, PlayerSubject searchPlayer) {
        this(count, filter, destination, manaValueBound, castFromGraveyardCount, requireDifferentNames,
                grantHaste, exileAtEndStep, false, animateFound, searchPlayer, false, true,
                null, null, 0);
    }

    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, int castFromGraveyardCount,
                               boolean requireDifferentNames, boolean grantHaste, boolean exileAtEndStep,
                               AnimatePermanentsEffect animateFound, boolean battlefieldIfChosenBeholdType) {
        this(count, filter, destination, manaValueBound, castFromGraveyardCount, requireDifferentNames,
                grantHaste, exileAtEndStep, false, animateFound, Subjects.you(),
                battlefieldIfChosenBeholdType, true, null, null, 0);
    }

    /** Unrestricted single-card tutor to hand (e.g. Diabolic Tutor). */
    public SearchLibraryEffect() {
        this(new Fixed(1), null, LibrarySearchDestination.HAND, null, 1, false, false, false, false, null,
                Subjects.you(), false, true, null, null, 0);
    }

    /** Single card matching {@code filter} to hand (basic land, artifact, creature, …). */
    public SearchLibraryEffect(CardPredicate filter) {
        this(new Fixed(1), filter, LibrarySearchDestination.HAND, null, 1, false, false, false, false, null,
                Subjects.you(), false, true, null, null, 0);
    }

    /** Single card matching {@code filter} to the given destination. */
    public SearchLibraryEffect(CardPredicate filter, LibrarySearchDestination destination) {
        this(new Fixed(1), filter, destination, null, 1, false, false, false, false, null,
                Subjects.you(), false, true, null, null, 0);
    }

    /** Single-card search that may put the selected card onto the battlefield tapped when an opponent controls more lands. */
    public SearchLibraryEffect(CardPredicate filter, LibrarySearchDestination destination,
                               boolean battlefieldIfOpponentControlsMoreLands) {
        this(new Fixed(1), filter, destination, null, 1, false, false, false, false, null,
                Subjects.you(), false, true, null, null, 0,
                battlefieldIfOpponentControlsMoreLands);
    }

    /** Single card matching {@code filter} to the battlefield with one counter on it. */
    public SearchLibraryEffect(CardPredicate filter, LibrarySearchDestination destination,
                               CounterType battlefieldCounter) {
        this(new Fixed(1), filter, destination, null, 1, false, false, false, false, null,
                Subjects.you(), false, true, battlefieldCounter, null, 0);
    }

    /** Single card matching {@code filter} to the battlefield with an as-enters counter effect. */
    public SearchLibraryEffect(CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, EnterWithCountersEffect enterWithCounters) {
        this(new Fixed(1), filter, destination, manaValueBound, 1, false, false, false, false, null,
                Subjects.you(), false, true, null, enterWithCounters, 0);
    }

    /** Up to {@code count} cards matching {@code filter} to the given destination. */
    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination) {
        this(count, filter, destination, null, 1, false, false, false, false, null,
                Subjects.you(), false, true, null, null, 0);
    }

    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               int castFromGraveyardCount) {
        this(count, filter, destination, null, castFromGraveyardCount, false, false, false, false, null,
                Subjects.you(), false, true, null, null, 0);
    }

    /**
     * Tutor for {@code count} cards to hand normally, {@code castFromGraveyardCount} when cast from a
     * graveyard (flashback). A {@code null} filter is an unrestricted tutor (e.g. Increasing Ambition).
     */
    public SearchLibraryEffect(CardPredicate filter, int count, int castFromGraveyardCount) {
        this(new Fixed(count), filter, LibrarySearchDestination.HAND, null, castFromGraveyardCount, false, false, false, false, null,
                Subjects.you(), false, true, null, null, 0);
    }

    /** Single card matching {@code filter} to the given destination with a dynamic mana-value bound. */
    public SearchLibraryEffect(CardPredicate filter, LibrarySearchDestination destination, ManaValueBound manaValueBound) {
        this(new Fixed(1), filter, destination, manaValueBound, 1, false, false, false, false, null,
                Subjects.you(), false, true, null, null, 0);
    }

    /** Single card matching {@code filter} with a dynamic mana-value bound and configurable shuffling. */
    public SearchLibraryEffect(CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, boolean shuffleAfterSelection) {
        this(new Fixed(1), filter, destination, manaValueBound, 1, false, false, false, false, null,
                Subjects.you(), false, shuffleAfterSelection);
    }

    /**
     * Up to {@code count} cards matching {@code filter} to {@code destination} with a mana-value bound
     * and optional distinct-names constraint (Uncage the Menagerie).
     */
    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               ManaValueBound manaValueBound, boolean requireDifferentNames) {
        this(count, filter, destination, manaValueBound, 1, requireDifferentNames, false, false, false, null,
                Subjects.you(), false, true, null, null, 0);
    }

    /**
     * Single card matching {@code filter} onto the battlefield, optionally with haste and/or exiled
     * at the beginning of the next end step (Zirilan of the Claw).
     */
    public SearchLibraryEffect(CardPredicate filter, LibrarySearchDestination destination,
                               boolean grantHaste, boolean exileAtEndStep) {
        this(new Fixed(1), filter, destination, null, 1, false, grantHaste, exileAtEndStep, false, null,
                Subjects.you(), false, true, null, null, 0);
    }

    /** Single card matching {@code filter} onto the battlefield with haste and a delayed return to hand. */
    public SearchLibraryEffect(CardPredicate filter, LibrarySearchDestination destination,
                               boolean grantHaste, boolean exileAtEndStep, boolean returnToHandAtEndStep) {
        this(new Fixed(1), filter, destination, null, 1, false, grantHaste, exileAtEndStep,
                returnToHandAtEndStep, null, Subjects.you(), false, true, null, null, 0);
    }

    /**
     * Up to {@code count} cards matching {@code filter} onto the battlefield, each animated by
     * {@code animateFound} as it enters (Nissa, Worldwaker).
     */
    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, AnimatePermanentsEffect animateFound) {
        this(count, filter, LibrarySearchDestination.BATTLEFIELD, null, 1, false, false, false, false, animateFound,
                Subjects.you(), false, true, null, null, 0);
    }

    /** Single-card search using the specified player as the library owner. */
    public SearchLibraryEffect(DynamicAmount count, CardPredicate filter, LibrarySearchDestination destination,
                               PlayerSubject searchPlayer) {
        this(count, filter, destination, null, 1, false, false, false, false, null, searchPlayer, false, true,
                null, null, 0);
    }

    /** Up to {@code count} matching cards to the battlefield tapped, only after this source was sacrificed. */
    /** Unrestricted single-card tutor that leaves the library shuffle to a later effect. */
    public static SearchLibraryEffect withDeferredShuffle() {
        return new SearchLibraryEffect(new Fixed(1), null, LibrarySearchDestination.HAND, null, 1,
                false, false, false, false, null, Subjects.you(), false, false, null, null, 0);
    }

    /** Single-card search that shuffles, then places the selected card at a fixed position from the top. */
    public static SearchLibraryEffect topOfLibraryAtPosition(CardPredicate filter, int position) {
        if (position < 0) {
            throw new IllegalArgumentException("Library position cannot be negative");
        }
        return new SearchLibraryEffect(new Fixed(1), filter, LibrarySearchDestination.TOP_OF_LIBRARY, null, 1,
                false, false, false, false, null, Subjects.you(), false, true,
                null, null, position);
    }

    /** Single-card unrestricted search limited to the top third of the library. */
    public static SearchLibraryEffect topThirdOfLibraryToHand() {
        return new SearchLibraryEffect(new Fixed(1), null, LibrarySearchDestination.HAND, null, 1,
                false, false, false, false, null, Subjects.you(), false, true,
                null, null, 0, false, 3);
    }

    /**
     * The player target of "target player searches" and the battlefield-under-target-player destination, else the
     * permanent target a filter reads ("cards with the same name as target creature", Pack Hunt): only a target
     * subject declares it, so declaration and the bound filter can't disagree; the card's target filter narrows it.
     */
    @Override
    public TargetSpec targetSpec() {
        if (destination == LibrarySearchDestination.BATTLEFIELD_TAPPED_UNDER_TARGET_PLAYER
                || searchPlayer.declaresTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        if (readsTargetPermanent(filter)) {
            return TargetSpec.benign(TargetPredicates.permanent());
        }
        // Tithe: count scales off whether the targeted opponent controls more lands.
        return count instanceof FixedIfTargetPlayerControlsMoreLands
                ? TargetSpec.benign(TargetPredicates.player())
                : TargetSpec.NONE;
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
