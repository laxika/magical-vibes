package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.SearchPart;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ManaValueBound;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SearchParts;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves a {@link SearchLibraryEffect}: the player its {@code searchPlayer} names (the controller by default) searches
 * their library, and the other zones of a "library and graveyard" search. "Library and/or graveyard" is asked about first.
 *
 * <p>The search goes through its {@link SearchPart}s, one for most, each with its limits, bound to what they read as the
 * search begins, and the cards it can find: those of {@link LibrarySearchSupport.BegunSearch#searchableCards}, so a
 * search an opponent's Aven Mindcensor limits to cards none of which match ends like any other search finding nothing.
 * The first effect of a search begins it, a later one ({@code continuesPreviousSearch}, CR 701.23h) continues it without
 * recording a second search. Several searchers each search in a run of their own ({@link RepeatEffect.ForPlayer}). A
 * search for a card with a stated quality can fail to find, and reveals its pick for some destinations
 * ({@link SearchLibraryEffect#reveals}); one for any card does neither.
 *
 * <p>The {@link SearchLibraryEffect#followingSteps} are added behind the search once, as it begins, and it only selects
 * ({@code LibrarySelectionService}): its cards stay where they are until those steps move them.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SearchLibraryEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final LibrarySearchSupport librarySearchSupport;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SearchLibraryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var search = (SearchLibraryEffect) effect;
        // A later part of a search looks on in the same library without what the parts before it found.
        List<UUID> alreadyFound = search.continuesPreviousSearch()
                ? entry.getResolutionResults().outcome(StepKind.SEARCH).objectIds() : List.of();
        entry.recordStep(StepKind.SEARCH, StepOutcome.NONE);
        List<UUID> searcherIds = subjectResolutionService.players(gameData, entry, search, search.searchPlayer());
        // A player who is asked is "that player" of a run too: their answer takes the resolution up again.
        if (searcherIds.size() > 1 || !searcherIds.isEmpty() && !search.onlyFinds()
                && search.instruction() == SearchLibraryEffect.Instruction.MAY_SEARCH
                && !(search.searchPlayer() instanceof PlayerSubject.You)) {
            searchOneAfterAnother(gameData, entry, search, searcherIds);
            return;
        }
        if (searcherIds.isEmpty()) return;
        UUID searcherId = searcherIds.getFirst();
        if (search.parts() instanceof SearchParts.OneForEach) {
            addStepsBehind(entry, Stream.concat(Stream.of(RepeatEffect.addingUp(
                    new Fixed(count(gameData, entry, search, amountContext(gameData, entry, searcherId))),
                    StepKind.SEARCH, search.oneOfThem())), search.followingSteps().stream()).toList());
            return;
        }
        if (search.instruction().asks()) {
            askWhetherToSearch(gameData, entry, search, searcherId);
            return;
        }
        boolean libraryLeftOut = search.instruction() == SearchLibraryEffect.Instruction.WITHOUT_LIBRARY;
        // Who searches a library is part of the step even when nothing is found: that player shuffles.
        entry.recordStep(StepKind.SEARCH, StepOutcome.ofAmount(0, libraryLeftOut ? List.of() : List.of(searcherId)));
        LibrarySearchSupport.BegunSearch begun = libraryLeftOut ? null : search.continuesPreviousSearch()
                ? librarySearchSupport.continueSearch(gameData, searcherId, false)
                : librarySearchSupport.beginSearch(gameData, searcherId, false);
        if (begun == null && search.parts() instanceof SearchParts.SameNameAsEach each && each.optional()) {
            return;
        }
        // The steps behind the search move the cards, and "then shuffle" is one of them, which happens whatever the
        // search finds and when it is prevented (Leonin Arbiter's ruling).
        addStepsBehind(entry, search.followingSteps());
        if (begun == null && search.otherZones().isEmpty()) {
            return;
        }

        AmountContext amountContext = amountContext(gameData, entry, searcherId);
        int count = count(gameData, entry, search, amountContext);
        Integer boundValue = boundValue(gameData, search, amountContext);
        String playerName = gameData.playerIdToName.get(searcherId);
        List<Card> library = begun == null ? List.of() : begun.searchableCards(gameData);
        List<Card> elsewhere = search.otherZones().stream()
                .flatMap(zone -> LibrarySearchSupport.cardsIn(gameData, zone, searcherId).stream()).toList();

        // "A card with the same name" as the triggering permanent, read as the ability resolves (Verdant Succession).
        List<CardPredicate> wanted = switch (search.parts()) {
            case SearchParts.AndFor(List<CardPredicate> others) ->
                    Stream.concat(Stream.of(search.filter()), others.stream()).toList();
            case SearchParts.SameNameAsEach each ->
                    subjectResolutionService.sameNameAsEach(gameData, entry, search, each, search.filter());
            case SearchParts.FirstTo ignored -> Collections.nCopies(2, search.filter());
            case SearchParts.OneForEach ignored ->
                    throw new IllegalStateException("Each of its searches is a search by itself");
            case null -> Collections.singletonList(search.filter());
        };
        List<Card> deck = gameData.playerDecks.getOrDefault(searcherId, List.of());
        int topLibraryCardLimit = topLibraryCardLimit(deck.size(), search.topLibraryFractionDenominator());
        List<Card> searched = new ArrayList<>(library);
        if (topLibraryCardLimit > 0) {
            searched.retainAll(deck.subList(0, topLibraryCardLimit));
        }
        searched.addAll(elsewhere);
        searched.removeIf(card -> alreadyFound.contains(card.getId()));
        List<SearchPart> parts = new ArrayList<>();
        for (int i = 0; i < wanted.size(); i++) {
            parts.add(part(gameData, entry, search, searcherId, amountContext, boundValue, searched, wanted.get(i), count, i,
                    begun != null));
        }
        SearchPart first = parts.isEmpty() ? null : parts.getFirst();
        parts.removeIf(part -> part.count() <= 0);
        // Whoever chose to search is shown what the search can find, also when that is nothing.
        boolean shownAnyway = search.instruction() == SearchLibraryEffect.Instruction.CHOSE_TO_SEARCH && first != null;

        if (!shownAnyway && begun != null && deck.isEmpty() && elsewhere.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(
                    playerName + " searches their library but it is empty."));
            return;
        }
        // "Up to X" with X=0 still searches and shuffles (Uncage the Menagerie ruling).
        if (!shownAnyway && parts.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(playerName + " searches their library."));
            return;
        }

        String searches = playerName + " searches their " + zones(begun != null, search);
        LibrarySearchParams params = librarySearchSupport.atNextPart(gameData, LibrarySearchParams
                .builder(searcherId, List.of())
                .withoutLibrary(begun == null)
                .destination(LibrarySearchDestination.KEEP_IN_LIBRARY)
                .topLibraryCardLimit(topLibraryCardLimit)
                .laterParts(parts)
                .build());
        if (!params.cards().isEmpty()) {
            librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun, params, params.partPrompt(),
                    params.canFailToFind(), searches + ".");
            log.info("Game {} - {} searches library for {} card(s) to {} ({} matches)", gameData.id, playerName,
                    params.remainingCount(), search.destination(), params.cards().size());
            return;
        }
        if (!params.found().isEmpty()) {
            gameLogService.append(gameData, GameLog.text(searches + "."));
            librarySearchSupport.recordFound(gameData, entry, params);
            return;
        }
        // A card that may be cast during the search is still offered when the search can find nothing.
        if (shownAnyway || librarySearchSupport.librarySearchCastableCards(gameData, searcherId).stream()
                .anyMatch(library::contains)) {
            librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun, params.toBuilder().canFailToFind(true)
                            .limits(first.limits()).remainingCount(first.count()).prompt(first.prompt()).build(),
                    first.prompt() + ".", true, searches + ".");
            return;
        }
        String noMatch = parts.size() > 1 && !(search.parts() instanceof SearchParts.FirstTo) ? "matching cards"
                // Pluralize the target description ("artifact card" -> "artifact cards", "card named X" -> "cards named
                // X"); a mana-value-bound description stays singular ("creature card with mana value N").
                : boundValue != null ? describe(search, wanted.getFirst(), boundValue)
                : describe(search, wanted.getFirst(), null).replaceFirst("\\bcard\\b", "cards");
        gameLogService.append(gameData, GameLog.text(searches + " but finds no " + noMatch + "."));
        log.info("Game {} - {} searches library, no {} found", gameData.id, playerName, noMatch);
    }

    /**
     * "Each player searches their library": one search for each of {@code searcherIds} in turn order, each a run of its
     * own that only finds (CR 701.23i), and behind them the steps that act on what all of them found together (CR 608.2e).
     */
    private static void searchOneAfterAnother(GameData gameData, StackEntry entry, SearchLibraryEffect search,
                                              List<UUID> searcherIds) {
        entry.beginPlayerRuns();
        List<CardEffect> steps = new ArrayList<>();
        SubjectResolutionService.apnapOrder(gameData).stream().filter(searcherIds::contains).forEach(playerId ->
                steps.add(new RepeatEffect(new RepeatEffect.ForPlayer(playerId), search.inEachRun())));
        steps.add(new RepeatEffect(new RepeatEffect.ForEachPlayerEnds(), null));
        steps.addAll(search.followingSteps());
        addStepsBehind(entry, steps);
    }

    /**
     * "[That player] may search their library", "search your library and/or graveyard": asked of a player who can search
     * the library (CR 608.2d), before anything is shown, so the question says the same whatever the library holds. The
     * answer puts the search next in the resolution, for a no that of the other zones; so does a player who can't.
     */
    private void askWhetherToSearch(GameData gameData, StackEntry entry, SearchLibraryEffect search, UUID searcherId) {
        SearchLibraryEffect withoutTheLibrary = search.declined();
        if (!librarySearchSupport.maySearch(gameData, searcherId, searcherId)) {
            if (withoutTheLibrary != null) {
                addStepsBehind(entry, List.of(withoutTheLibrary));
            }
            return;
        }
        // An empty library is only worth a question where the others see something of the search.
        if (withoutTheLibrary == null && gameData.playerDecks.getOrDefault(searcherId, List.of()).isEmpty() && !search.reveals()
                && !librarySearchSupport.anyPermanentReactsToLibrarySearches(gameData)) {
            return;
        }
        AmountContext amountContext = amountContext(gameData, entry, searcherId);
        SearchPart part = part(gameData, entry, search, searcherId, amountContext,
                boundValue(gameData, search, amountContext), List.of(), search.filter(),
                count(gameData, entry, search, amountContext), 0, true);
        gameLogService.append(gameData, GameLog.text(
                gameData.playerIdToName.get(searcherId) + " may search their library."));
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.MaySearchLibraryChoice(searcherId, search,
                withoutTheLibrary == null
                        ? "Do you search? " + LibrarySearchParams.partPrompt(part.prompt(), part.count())
                        : "Do you search your library too? " + LibrarySearchParams.partPrompt(part.prompt(), part.count())
                                + " If you don't, you search only your " + zones(false, search) + "."));
    }

    /** The mana value the search's bound comes to, or {@code null} without one. */
    private Integer boundValue(GameData gameData, SearchLibraryEffect search, AmountContext amountContext) {
        ManaValueBound bound = search.manaValueBound();
        return bound == null ? null
                : amountEvaluationService.evaluate(gameData, bound.amount(), amountContext) + bound.offset();
    }

    private static void addStepsBehind(StackEntry entry, List<CardEffect> steps) {
        if (!steps.isEmpty()) {
            entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), steps, false);
        }
    }

    /** What the search counts, for the searcher as the player who controls it when several players may search. */
    private AmountContext amountContext(GameData gameData, StackEntry entry, UUID searcherId) {
        return AmountContext.forStackEntry(entry, resolveSource(gameData, entry)).withControllerId(searcherId);
    }

    private int count(GameData gameData, StackEntry entry, SearchLibraryEffect search, AmountContext amountContext) {
        return (entry.isCastWithFlashback() || entry.getSourceZone() == Zone.GRAVEYARD)
                && search.castFromGraveyardCount() != 1
                ? search.castFromGraveyardCount()
                : Math.max(0, amountEvaluationService.evaluate(gameData, search.count(), amountContext));
    }

    /**
     * The {@code index}th part of the search: what it looks for, bound to what its subjects name now (CR 608.2h: "a
     * different name than each Aura you control", "an Aura card that could enchant that creature"), among which cards,
     * those of the library only if it is {@code inLibrary}.
     */
    private SearchPart part(GameData gameData, StackEntry entry, SearchLibraryEffect search, UUID searcherId,
                            AmountContext amountContext, Integer boundValue, List<Card> searched, CardPredicate wanted,
                            int count, int index, boolean inLibrary) {
        CardPredicate described = AmountEvaluationService.bindTriggeringSpellName(gameData,
                AmountEvaluationService.bindTriggeringPermanentName(gameData, wanted, entry, gameQueryService), entry);
        CardPredicate filter = subjectResolutionService.bindCouldEnchant(gameData, entry, search, searcherId,
                gameData.playerDecks.getOrDefault(searcherId, List.of()),
                amountEvaluationService.bindAmounts(gameData, subjectResolutionService.bindCardSubjects(
                        gameData, entry, search, described), amountContext), true);
        LibrarySearchDestination place = search.destination();
        boolean laterOfSplit = false;
        if (search.parts() instanceof SearchParts.FirstTo(int first, LibrarySearchDestination others)) {
            laterOfSplit = index > 0;
            place = laterOfSplit ? others : place;
            count = laterOfSplit ? count - first : Math.min(first, count);
        }
        // A split search may find a card that can't enter: it stays in the library, and the other goes to its place.
        boolean entering = search.parts() instanceof SearchParts.FirstTo ? false
                : place == LibrarySearchDestination.BATTLEFIELD || place == LibrarySearchDestination.BATTLEFIELD_TAPPED;
        SearchLimits limits = new SearchLimits(filter, boundValue, boundValue != null && search.manaValueBound().exact(),
                search.totalManaValueBound(), search.together(), entering);
        List<Card> cards = librarySearchSupport.stillFindable(gameData, limits, searched, List.of(), searcherId, true);
        if (search.totalManaValueBound() != null) {
            count = Math.min(count, cards.size());
        }
        String offered = describe(search, described, boundValue)
                + (search.together() == SearchLimits.Together.SHARED_LAND_TYPE ? " that shares a land type with the others" : "");
        return new SearchPart(limits, cards, count, prompt(offered, search, place, count, inLibrary),
                search.statesQuality() || search.optionalCount(), search.mayLeavePublicCards(), laterOfSplit);
    }

    /** The places the search looks through, "graveyard, hand, and library", the library only when it is searched. */
    private static String zones(boolean library, SearchLibraryEffect search) {
        List<String> names = new ArrayList<>();
        for (Zone zone : List.of(Zone.GRAVEYARD, Zone.HAND)) {
            if (search.otherZones().contains(zone)) {
                names.add(zone == Zone.HAND ? "hand" : "graveyard");
            }
        }
        if (library) {
            names.add(names.size() == 1 ? 0 : names.size(), "library");
        }
        if (search.otherZones().contains(Zone.OUTSIDE_GAME)) {
            names.add("cards outside the game");
        }
        return names.size() <= 2 ? String.join(" and ", names)
                : String.join(", ", names.subList(0, names.size() - 1)) + ", and " + names.getLast();
    }

    private Permanent resolveSource(GameData gameData, StackEntry entry) {
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        return source != null ? source : entry.getSourcePermanentSnapshot();
    }

    private int topLibraryCardLimit(int librarySize, int denominator) {
        if (denominator <= 0) {
            return 0;
        }
        return Math.min(librarySize, (librarySize + denominator - 1) / denominator);
    }

    /** Human description of what a part of the search looks for, e.g. "creature card with mana value 3 or less". */
    private static String describe(SearchLibraryEffect search, CardPredicate filter, Integer boundValue) {
        String desc = CardPredicateUtils.describeFilter(filter);
        if (!desc.contains("card")) {
            desc += " card";
        }
        if (boundValue != null) {
            desc += " with mana value " + boundValue + (search.manaValueBound().exact() ? "" : " or less");
        }
        if (search.totalManaValueBound() != null) {
            desc += " with total mana value " + search.totalManaValueBound() + " or less";
        }
        return desc;
    }

    /** What the searcher is asked, without the number of cards still to find and the full stop. */
    private static String prompt(String desc, SearchLibraryEffect search, LibrarySearchDestination place, int count,
                                 boolean inLibrary) {
        String distinct = switch (search.together()) {
            case DIFFERENT_NAMES -> " with a different name";
            case DIFFERENT_POWERS -> " with a different power";
            case SHARED_LAND_TYPE, ANYTHING -> "";
        };
        String reveal = search.reveals() ? "reveal and " : "";
        String and = count > 1 ? " to " : " and ";
        String it = count > 1 ? "put " : "put it ";
        return "Search your " + zones(inLibrary, search) + " for " + ("AEIOUaeiou".indexOf(desc.charAt(0)) < 0
                ? "a " : "an ") + desc + distinct + switch (place) {
            case HAND -> " to " + reveal + "put into your hand";
            case TOP_OF_LIBRARY -> (search.reveals() ? ", reveal it" : "") + ", then shuffle and put that card on top";
            case EXILE, EXILE_IMPRINT, EXILE_WITH_SOURCE -> " to exile";
            case GRAVEYARD -> and + it + "into your graveyard";
            case BATTLEFIELD_TAPPED -> and + it + "onto the battlefield tapped";
            case BATTLEFIELD -> and + it + "onto the battlefield";
            default -> search.reveals() ? " to reveal" : "";
        };
    }
}
