package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.LibrarySearchScope;
import com.github.laxika.magicalvibes.model.PendingEachPlayerLibraryExile;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.SearchPart;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.model.trigger.Trigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.LibrarySearchCastPermission;
import com.github.laxika.magicalvibes.model.effect.LibraryNinjutsuEffect;
import com.github.laxika.magicalvibes.model.effect.OppositionAgentEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentSearchesTopCardsInsteadEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.library.LibrarySearchRestrictions;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Shared library search helpers used by every normal Library Search effect handler and by
 * input handlers that continue async search flows.
 *
 * <p>The bookkeeping of a search goes through one place: {@link #beginSearch} (or {@link #continueSearch} for a later
 * part of the same search, or {@link #maySearch} then {@link #chooseToSearch} for a "may search") checks whether the
 * search may happen and records it, and returns a {@link BegunSearch}. A begun search either offers its cards through
 * {@code sendLibrarySearchToPlayer}, which never records, or ends without a choice through {@link #endSearch}. The
 * later picks of one begun search (the to-hand, same-name, subtype and colour pick queues) stay within the card ids it
 * fixed as it began. Nothing else presents a search, and nothing else records one. The cards a search fixes as it
 * begins are kept on the resolving {@link StackEntry} ({@link LibrarySearchScope}), so a later effect of the same
 * search ({@link #continueSearch}) keeps to them.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LibrarySearchSupport {

    private final GameLogService gameLogService;
    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameQueryService gameQueryService;
    private static final Trigger YOU_SEARCH = Triggers.youSearchYourLibrary();
    private static final Trigger OPPONENT_SEARCHES = Triggers.opponentSearchesTheirLibrary();
    @Autowired
    @Lazy
    private ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @Autowired
    private ReverseMiracleSupport reverseMiracleSupport;
    @Autowired
    private PredicateEvaluationService predicateEvaluationService;
    @Autowired
    @Lazy
    private AmountEvaluationService amountEvaluationService;

    /**
     * A library search that is allowed to happen and has begun. Holding one proves the prevention check passed and,
     * unless it continues an earlier part of the same search, that the search has been recorded. It also fixes the
     * library cards the search can find when it begins: an opponent's Aven Mindcensor replaces the search with one of
     * the top cards of that library, which is still a search of it (CR 701.23f), and those top cards stay the same for
     * the whole search (its ruling). Only {@link LibrarySearchSupport} makes one.
     */
    public static final class BegunSearch {

        private final UUID searcherId;
        private final UUID libraryOwnerId;
        /** The library cards the search can find, or {@code null} for the whole library. */
        private final Set<UUID> searchableCardIds;

        private BegunSearch(UUID searcherId, UUID libraryOwnerId, Set<UUID> searchableCardIds) {
            this.searcherId = searcherId;
            this.libraryOwnerId = libraryOwnerId;
            this.searchableCardIds = searchableCardIds == null ? null : Set.copyOf(searchableCardIds);
        }

        /** The player searching. */
        public UUID searcherId() {
            return searcherId;
        }

        /** The player whose library is searched. */
        public UUID libraryOwnerId() {
            return libraryOwnerId;
        }

        /** Whether the searcher searches their own library: only such a search is recorded (Ob Nixilis, Unshackled's ruling). */
        public boolean ownLibrary() {
            return searcherId.equals(libraryOwnerId);
        }

        /**
         * The cards of the searched library the search can find, in library order: the whole library, or what is left
         * of the top cards fixed as the search began. A handler filters these, never the whole library, so "no card
         * among the top cards matches" is its ordinary "finds nothing".
         */
        public List<Card> searchableCards(GameData gameData) {
            List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
            if (deck == null) {
                return List.of();
            }
            if (searchableCardIds == null) {
                return List.copyOf(deck);
            }
            return deck.stream().filter(card -> searchableCardIds.contains(card.getId())).toList();
        }

        /** The ids of {@link #searchableCards}, for picks that go on within this search across interactions. */
        public Set<UUID> searchableCardIds(GameData gameData) {
            return searchableCards(gameData).stream().map(Card::getId)
                    .collect(java.util.stream.Collectors.toSet());
        }
    }

    /** {@link #beginSearch(GameData, UUID, UUID, boolean)} of the searcher's own library. */
    public BegunSearch beginSearch(GameData gameData, UUID searcherId, boolean shuffleWhenPrevented) {
        return beginSearch(gameData, searcherId, searcherId, shuffleWhenPrevented);
    }

    /**
     * Begins {@code searcherId}'s search of {@code libraryOwnerId}'s library. When a rule stops the search (Leonin
     * Arbiter, Stranglehold) it is logged, the library is shuffled when {@code shuffleWhenPrevented} (a prevented
     * "search ..., then shuffle" still shuffles; a prevented "you may search" does not, the Leonin Arbiter rulings), and
     * {@code null} is returned: no search happened, so nothing is recorded. A handler that also searches other zones
     * goes on with those. Otherwise the search is recorded, when it is of the searcher's own library, and the begun
     * search is returned. Looking through a library is searching it whether or not a card is found (CR 701.23a).
     */
    public BegunSearch beginSearch(GameData gameData, UUID searcherId, UUID libraryOwnerId,
                                   boolean shuffleWhenPrevented) {
        return beginSearch(gameData, searcherId, libraryOwnerId, shuffleWhenPrevented, resolvingControllerId(gameData));
    }

    private BegunSearch beginSearch(GameData gameData, UUID searcherId, UUID libraryOwnerId,
                                    boolean shuffleWhenPrevented, UUID causingControllerId) {
        if (isSearchPrevented(gameData, searcherId, libraryOwnerId, shuffleWhenPrevented, causingControllerId)) {
            return null;
        }
        BegunSearch begun = fixSearchableCards(gameData, searcherId, libraryOwnerId);
        recordSearch(gameData, begun);
        return begun;
    }

    /** {@link #continueSearch(GameData, UUID, UUID, boolean)} of the searcher's own library. */
    public BegunSearch continueSearch(GameData gameData, UUID searcherId, boolean shuffleWhenPrevented) {
        return continueSearch(gameData, searcherId, searcherId, shuffleWhenPrevented);
    }

    /**
     * A later part of a search an earlier effect of the same spell or ability began: several "search ... for"
     * instructions before one "then shuffle" are one search (CR 701.23h), so it is checked like
     * {@link #beginSearch(GameData, UUID, UUID, boolean)} but never recorded again, and it looks through the cards the
     * search fixed as it began (Aven Mindcensor's top cards stay the same for the whole search, its ruling), less those
     * already found. The first part always begins the search; only the parts after it continue it. With no begun part
     * on the resolving entry (the first part was prevented) the cards are fixed now.
     */
    public BegunSearch continueSearch(GameData gameData, UUID searcherId, UUID libraryOwnerId,
                                      boolean shuffleWhenPrevented) {
        return continueSearch(gameData, searcherId, libraryOwnerId, shuffleWhenPrevented,
                resolvingControllerId(gameData));
    }

    private BegunSearch continueSearch(GameData gameData, UUID searcherId, UUID libraryOwnerId,
                                       boolean shuffleWhenPrevented, UUID causingControllerId) {
        if (isSearchPrevented(gameData, searcherId, libraryOwnerId, shuffleWhenPrevented, causingControllerId)) {
            return null;
        }
        StackEntry resolving = resolvingEntry(gameData);
        LibrarySearchScope begunScope = resolving == null ? null
                : resolving.begunLibrarySearch(searcherId, libraryOwnerId);
        if (begunScope != null) {
            return new BegunSearch(searcherId, libraryOwnerId, begunScope.searchableCardIds());
        }
        return fixSearchableCards(gameData, searcherId, libraryOwnerId);
    }

    /**
     * Whether {@code searcherId} could search {@code libraryOwnerId}'s library now, for a "may search" asked before
     * anything is shown: a player who can't search can't choose to (CR 608.2d), and nothing is shuffled. A prevention
     * is logged. Nothing is recorded; {@link #chooseToSearch} records the search once the player chooses it.
     */
    public boolean maySearch(GameData gameData, UUID searcherId, UUID libraryOwnerId) {
        return checkSearchRestriction(gameData, searcherId, libraryOwnerId, resolvingControllerId(gameData));
    }

    /**
     * {@code searcherId} has chosen to make a "may search" of {@code libraryOwnerId}'s library that
     * {@link #maySearch} allowed: the search begins and is recorded (own library only), whatever it finds.
     */
    public BegunSearch chooseToSearch(GameData gameData, UUID searcherId, UUID libraryOwnerId) {
        BegunSearch begun = fixSearchableCards(gameData, searcherId, libraryOwnerId);
        recordSearch(gameData, begun);
        return begun;
    }

    /**
     * Ends a begun search that offers no choice: the library is empty, no searchable card matches, or it looks for zero
     * cards ("up to X" with X = 0 still searches and shuffles, the Uncage the Menagerie ruling). The searched library
     * is shuffled when {@code shuffle} (a missing library is not), then {@code logMessage} is logged when non-null.
     */
    public void endSearch(GameData gameData, BegunSearch begun, boolean shuffle, String logMessage) {
        if (shuffle && gameData.playerDecks.get(begun.libraryOwnerId()) != null) {
            LibraryShuffleHelper.shuffleLibrary(gameData, begun.libraryOwnerId());
        }
        if (logMessage != null) {
            gameLogService.append(gameData, GameLog.text(logMessage));
        }
    }

    /**
     * Those of {@code cards}, cards of {@code libraryOwnerId}'s library, a search with {@code limits} that has already
     * found {@code found} can still find: the one reading of the limits, for the first card a search offers, for each
     * later one, and for what an Opposition Agent's player may choose for the searcher. A card already found is not
     * found again.
     */
    public List<Card> stillFindable(GameData gameData, SearchLimits limits, List<Card> cards, List<Card> found,
                                    UUID libraryOwnerId) {
        int manaValueLeft = limits.totalManaValue() == null ? Integer.MAX_VALUE
                : limits.totalManaValue() - found.stream().mapToInt(gameData::manaValueOf).sum();
        Set<UUID> foundIds = found.stream().map(Card::getId).collect(java.util.stream.Collectors.toSet());
        return cards.stream()
                .filter(card -> !foundIds.contains(card.getId()))
                .filter(card -> limits.filter() == null || predicateEvaluationService.matchesCardPredicate(
                        card, limits.filter(), null, gameData, libraryOwnerId))
                .filter(card -> card.hasAllCardNames() || withinManaValue(gameData, limits, card, manaValueLeft)
                        && (!limits.entering() || canEnter(gameData, card, libraryOwnerId)))
                .filter(card -> found.stream().allMatch(other -> together(gameData, limits, card, other, libraryOwnerId)))
                .toList();
    }

    /** Whether nothing keeps {@code card} from entering the battlefield from the zone it is in ({@code ownerId}'s). */
    private boolean canEnter(GameData gameData, Card card, UUID ownerId) {
        return !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card,
                inGraveyard(gameData, card, ownerId) ? Zone.GRAVEYARD : Zone.LIBRARY);
    }

    private static boolean inGraveyard(GameData gameData, Card card, UUID ownerId) {
        return contains(gameData.playerGraveyards.get(ownerId), card);
    }

    private static boolean contains(List<Card> zone, Card card) {
        return zone != null && zone.stream().anyMatch(inZone -> inZone.getId().equals(card.getId()));
    }

    /**
     * The search at the next of its {@link LibrarySearchParams#laterParts()} that can find a card, among the cards it
     * could find as it began less those already found, or over ({@link LibrarySearchParams#cards()} empty) when none
     * can. A matching card in the graveyard, a public zone, has to be found when nothing is taken from the library
     * instead (CR 701.23b), so a part with no other choice finds it without asking.
     */
    public LibrarySearchParams atNextPart(GameData gameData, LibrarySearchParams params) {
        UUID ownerId = params.libraryOwnerId();
        boolean partBeforeFull = params.remainingCount() <= 0;
        List<Card> found = new ArrayList<>(params.found());
        for (int i = 0; i < params.laterParts().size(); i++) {
            SearchPart part = params.laterParts().get(i);
            if (part.onlyAfterFullPart() && !partBeforeFull) {
                continue;
            }
            List<Card> offered = stillFindable(gameData, part.limits(), part.cards().stream()
                    .filter(card -> contains(gameData.playerDecks.get(ownerId), card)
                            || inGraveyard(gameData, card, ownerId)).toList(), found, ownerId);
            partBeforeFull = false;
            boolean mustFind = offered.stream().anyMatch(card -> inGraveyard(gameData, card, ownerId));
            if (mustFind && offered.size() == 1 && !agentDecides(gameData, params)) {
                found.add(offered.getFirst());
                continue;
            }
            if (!offered.isEmpty()) {
                return params.toBuilder().cards(offered).found(found)
                        .laterParts(params.laterParts().subList(i + 1, params.laterParts().size()))
                        .limits(part.limits()).remainingCount(part.count()).prompt(part.prompt())
                        .canFailToFind(part.canFailToFind() && !mustFind)
                        .build();
            }
        }
        return params.toBuilder().cards(List.of()).found(found).laterParts(List.of()).remainingCount(0).build();
    }

    /** Whether an opposing Opposition Agent's player makes the search's choices. */
    private boolean agentDecides(GameData gameData, LibrarySearchParams params) {
        UUID decider = applyOppositionAgentControl(gameData, params).decisionPlayerId();
        return decider != null && !decider.equals(params.playerId());
    }

    /**
     * What a search that only selects did, once it is over: the found cards that are still where it found them are the
     * entry's {@link StepKind#SEARCH} step, with who searched, and for a search that reveals what it finds its
     * {@link StepKind#REVEAL} step too. A search that doesn't reveal them names none to the other players (CR 701.23e).
     */
    public void recordFound(GameData gameData, StackEntry entry, LibrarySearchParams params) {
        UUID ownerId = params.libraryOwnerId();
        List<Card> found = new ArrayList<>();
        List<MovedCard> places = new ArrayList<>();
        for (Card card : params.found()) {
            boolean inGraveyard = inGraveyard(gameData, card, ownerId);
            if (inGraveyard || contains(gameData.playerDecks.get(ownerId), card)) {
                found.add(card);
                places.add(new MovedCard(card.getId(), card.getId(), inGraveyard ? Zone.GRAVEYARD : Zone.LIBRARY, ownerId));
            }
        }
        StepOutcome outcome = found.isEmpty() ? StepOutcome.ofAmount(0, List.of(params.playerId()))
                : StepOutcome.ofObjects(found.stream().map(Card::getId).toList(), List.of(params.playerId()), places);
        entry.recordStep(StepKind.SEARCH, outcome);
        if (params.reveals() && !found.isEmpty()) {
            entry.recordStep(StepKind.REVEAL, outcome);
            GameLog.Builder revealed = GameLog.builder()
                    .text(gameData.playerIdToName.get(params.playerId()) + " reveals ");
            for (int i = 0; i < found.size(); i++) {
                revealed.text(i == 0 ? "" : ", ").card(found.get(i));
            }
            gameLogService.append(gameData, revealed.text(".").build());
        }
    }

    private static boolean withinManaValue(GameData gameData, SearchLimits limits, Card card, int manaValueLeft) {
        if (limits.manaValue() == null && limits.totalManaValue() == null) {
            return true;
        }
        int manaValue = gameData.manaValueOf(card);
        return manaValue <= manaValueLeft && (limits.manaValue() == null
                || (limits.manaValueExact() ? manaValue == limits.manaValue() : manaValue <= limits.manaValue()));
    }

    /** Whether one search can find both cards. */
    private boolean together(GameData gameData, SearchLimits limits, Card card, Card other, UUID libraryOwnerId) {
        return switch (limits.together()) {
            case ANYTHING -> true;
            // A card with every card name can be found in place of any of them, as often as there are such cards.
            case DIFFERENT_NAMES -> CardNames.differentInSearch(List.of(card, other), each -> true);
            case DIFFERENT_POWERS -> !Objects.equals(powerInLibrary(gameData, card, libraryOwnerId),
                    powerInLibrary(gameData, other, libraryOwnerId));
            case SHARED_LAND_TYPE -> gameQueryService.landTypesOf(card).stream()
                    .anyMatch(gameQueryService.landTypesOf(other)::contains);
        };
    }

    /**
     * A library card's power. A characteristic-defining power (Lhurgoyf) applies in every zone (CR 604.3), so it is
     * evaluated for the library's owner rather than read as the card's unset printed value.
     */
    private Integer powerInLibrary(GameData gameData, Card card, UUID ownerId) {
        return card.getStaticEffects().stream()
                .filter(SetPowerToughnessToAmountEffect.class::isInstance)
                .map(SetPowerToughnessToAmountEffect.class::cast)
                .findFirst()
                .map(cda -> Integer.valueOf(amountEvaluationService.evaluate(gameData, cda.power(),
                        AmountContext.forEstimation(ownerId))))
                .orElseGet(card::getPower);
    }

    /**
     * The one place a search is recorded: a player searching their own library is emitted as a rules event, the
     * turn's record of the search ({@code LibraryHistory.searched}) and what the "whenever ... searches their
     * library" abilities trigger on. A search of another player's library is not "their library".
     */
    private void recordSearch(GameData gameData, BegunSearch begun) {
        if (begun.ownLibrary()) {
            gameData.rulesEvents.emit(LibraryEvent.searched(begun.searcherId()));
        }
    }

    /**
     * Whether any permanent on the battlefield triggers on library searches. An optional search of an empty library is
     * offered only when this is true or the search reveals what it finds, since nothing else about it can be seen.
     */
    public boolean anyPermanentReactsToLibrarySearches(GameData gameData) {
        boolean[] found = {false};
        gameData.forEachBattlefield((controllerId, battlefield) -> {
            for (Permanent permanent : battlefield) {
                if (permanent.getCard().getTriggeredAbilities().stream().anyMatch(ability ->
                        ability.hasWatchedTrigger(YOU_SEARCH, Zone.BATTLEFIELD)
                                || ability.hasWatchedTrigger(OPPONENT_SEARCHES, Zone.BATTLEFIELD))) {
                    found[0] = true;
                }
            }
        });
        return found[0];
    }

    /**
     * The search's card ids fixed as it begins: the top cards an opponent's Aven Mindcensor limits it to, else all. They
     * are kept on the resolving entry for the later parts of the same search ({@link #continueSearch}).
     */
    private BegunSearch fixSearchableCards(GameData gameData, UUID searcherId, UUID libraryOwnerId) {
        int limit = opponentSearchTopCardsLimit(gameData, searcherId);
        Set<UUID> searchableCardIds = null;
        if (limit != Integer.MAX_VALUE) {
            List<Card> deck = gameData.playerDecks.getOrDefault(libraryOwnerId, List.of());
            searchableCardIds = deck.subList(0, Math.min(limit, deck.size())).stream()
                    .map(Card::getId).collect(java.util.stream.Collectors.toSet());
        }
        StackEntry resolving = resolvingEntry(gameData);
        if (resolving != null) {
            resolving.recordBegunLibrarySearch(new LibrarySearchScope(searcherId, libraryOwnerId, searchableCardIds));
        }
        return new BegunSearch(searcherId, libraryOwnerId, searchableCardIds);
    }

    /** The spell or ability resolving now, or the one parked for an answer, whose effects the search is part of. */
    private static StackEntry resolvingEntry(GameData gameData) {
        return gameData.resolvingEntry != null ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
    }

    /**
     * Starts the next targeted player's mandatory unrestricted search for a card to put on top of
     * their library. Players whose searches cannot start are skipped, while the remaining players
     * continue through the shared library-search interaction flow.
     */
    public boolean startNextTargetPlayerTopSearch(GameData gameData, LibrarySearchFollowUp followUp) {
        List<UUID> remaining = new ArrayList<>(followUp.remainingTargetPlayerTopSearches());
        while (!remaining.isEmpty()) {
            UUID playerId = remaining.remove(0);
            boolean started = performLibrarySearch(
                    gameData,
                    playerId,
                    card -> true,
                    "cards",
                    plainText("Search your library for a card, then shuffle and put that card on top."),
                    false,
                    LibrarySearchDestination.TOP_OF_LIBRARY,
                    followUp.withRemainingTargetPlayerTopSearches(remaining),
                    null);
            if (started) {
                return true;
            }
        }
        return false;
    }

    /**
     * Advances the queued {@link PendingEachPlayerLibraryExile}: begins the controller's search of
     * the next player's library for a nonland card to exile, skipping players whose library holds
     * no nonland card the search can find (they still shuffle) and players nobody may search (Leonin
     * Arbiter; that player still shuffles). Each library is its own search, recorded when it is the
     * searcher's own, and is presented like any other search (Aven Mindcensor, Opposition Agent).
     * Once every library has been searched the accumulated exiled cards are offered for free casting.
     *
     * <p>Returns {@code true} when a search or the free-cast choice was begun, {@code false} when
     * nothing remains to do and the caller should finish the resolution itself.
     */
    public boolean advanceEachPlayerNonlandExile(GameData gameData) {
        PendingEachPlayerLibraryExile state = gameData.pollPendingInteraction(PendingEachPlayerLibraryExile.class);
        if (state == null) {
            return false;
        }

        UUID searcherId = state.searcherId();
        String searcherName = gameData.playerIdToName.get(searcherId);
        List<UUID> remaining = new ArrayList<>(state.remainingPlayerIds());

        while (!remaining.isEmpty()) {
            UUID targetPlayerId = remaining.removeFirst();
            String targetName = gameData.playerIdToName.get(targetPlayerId);

            BegunSearch begun = beginSearch(gameData, searcherId, targetPlayerId, true, searcherId);
            if (begun == null) {
                gameLogService.append(gameData, GameLog.text(targetName + "'s library is shuffled."));
                continue;
            }

            List<Card> nonland = begun.searchableCards(gameData).stream()
                    .filter(card -> card.hasAllCardNames() || !card.hasType(CardType.LAND)).toList();
            if (nonland.isEmpty()) {
                endSearch(gameData, begun, true, searcherName + " finds no nonland card in "
                        + targetName + "'s library. Library is shuffled.");
                continue;
            }

            gameData.queueInteraction(new PendingEachPlayerLibraryExile(searcherId, remaining, state.exiledCardIds()));
            sendLibrarySearchToPlayer(gameData, begun,
                    LibrarySearchParams.builder(searcherId, new ArrayList<>(nonland))
                            .targetPlayerId(targetPlayerId)
                            .canFailToFind(true)
                            .destination(LibrarySearchDestination.EXILE_FOR_FREE_CAST)
                            .shuffleAfterSelection(true)
                            .build(),
                    "Search " + targetName + "'s library for a nonland card to exile.", false,
                    searcherName + " searches " + targetName + "'s library.");
            return true;
        }

        List<Card> castable = gameData.exiledCards(state.exiledCardIds()).stream()
                .filter(card -> exileFreeCastQueueSupport.offerFaces(
                        gameData, card, face -> !face.hasType(CardType.LAND)))
                .toList();
        if (castable.isEmpty()) {
            return false;
        }
        interactionHandlerRegistry.begin(gameData,
                PendingInteraction.CardPick.upTo(castable.size(), searcherId, castable,
                        CardChoiceContext.CastWithoutPaying.PROMPT, new CardChoiceContext.CastWithoutPaying()));
        return true;
    }

    /**
     * The whole of an unrevealed search of {@code controllerId}'s own library: it begins (a prevented search shuffles),
     * ends without a choice when the library is empty or none of its searchable cards matches, and otherwise offers the
     * matches. {@code prompt} may name a face-down permanent, rendered for the searcher (CR 708.5, 708.6). Returns true
     * when the matches were offered.
     *
     * @param attachToPermanentId when non-null (paired with
     *        {@link LibrarySearchDestination#BATTLEFIELD_ATTACHED_TO_PERMANENT}), the found card
     *        enters the battlefield attached to that permanent.
     */
    public boolean performLibrarySearch(
            GameData gameData,
            UUID controllerId,
            Predicate<Card> filter,
            String noMatchDescription,
            GameText prompt,
            boolean canFailToFind,
            LibrarySearchDestination destination,
            LibrarySearchFollowUp followUp,
            UUID attachToPermanentId) {
        BegunSearch begun = beginSearch(gameData, controllerId, true);
        if (begun == null) return false;

        List<Card> deck = gameData.playerDecks.get(controllerId);
        String playerName = gameData.playerIdToName.get(controllerId);

        if (deck == null || deck.isEmpty()) {
            endSearch(gameData, begun, true,
                    playerName + " searches their library but it is empty. Library is shuffled.");
            return false;
        }

        List<Card> matchingCards = begun.searchableCards(gameData).stream()
                .filter(card -> card.hasAllCardNames() || filter == null || filter.test(card))
                .toList();

        if (matchingCards.isEmpty()) {
            endSearch(gameData, begun, true,
                    playerName + " searches their library but finds no " + noMatchDescription + ". Library is shuffled.");
            log.info("Game {} - {} searches library, no {} found", gameData.id, playerName, noMatchDescription);
            return false;
        }

        sendLibrarySearchToPlayer(gameData, begun, LibrarySearchParams.builder(controllerId, matchingCards)
                .canFailToFind(canFailToFind)
                .prompt(prompt.renderPublic())
                .destination(destination)
                .followUp(followUp)
                .attachToPermanentId(attachToPermanentId)
                .build(), prompt, canFailToFind);

        log.info("Game {} - {} searches their library ({} matches)", gameData.id, playerName, matchingCards.size());
        return true;
    }

    /**
     * Whether {@code searchingPlayerId} may search {@code libraryOwnerId}'s library now; a prevention is logged. Payment
     * for a pay-to-ignore restriction is made by the searcher; the library owner is separate because some effects make
     * one player search another player's library.
     */
    private boolean checkSearchRestriction(GameData gameData, UUID searchingPlayerId,
                                           UUID libraryOwnerId, UUID causingControllerId) {
        LibrarySearchRestrictions.Restriction restriction = LibrarySearchRestrictions.find(
                gameData, gameQueryService, searchingPlayerId, libraryOwnerId, causingControllerId);
        if (restriction == null) {
            return true;
        }
        String playerName = gameData.playerIdToName.get(searchingPlayerId);
        if (restriction.source() == null) {
            gameLogService.append(gameData, GameLog.text(
                    playerName + "'s library search is prevented this turn."));
            log.info("Game {} - {} search prevented this turn", gameData.id, playerName);
            return false;
        }
        GameText sourceName = GameText.of(FaceDownVisibility.ref(gameData, restriction.source()));
        gameLogService.append(gameData, GameLog.builder().text(playerName + "'s library search is prevented by ")
                .text(sourceName).text(".").build());
        log.info("Game {} - {} search prevented by {}", gameData.id, playerName, sourceName);
        return false;
    }

    private UUID resolvingControllerId(GameData gameData) {
        if (gameData.currentlyResolvingControllerId != null) {
            return gameData.currentlyResolvingControllerId;
        }
        StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
        return pendingEntry == null ? null : pendingEntry.getControllerId();
    }

    /** Whether {@code card}, in a library, has one of {@code cardTypes}. */
    public boolean matchesCardTypes(GameData gameData, Card card, Set<CardType> cardTypes) {
        return cardTypes.stream().anyMatch(type -> gameQueryService.cardHasType(card, type, gameData));
    }

    /** Returns whether {@code card} carries a permission to be cast during its owner's library search. */
    public boolean isLibrarySearchCastableCard(Card card) {
        return card.getStaticEffects().stream()
                .anyMatch(LibrarySearchCastPermission.class::isInstance);
    }

    /** Returns the library-ninjutsu permission carried by {@code card}, if any. */
    public LibraryNinjutsuEffect libraryNinjutsuEffect(Card card) {
        return card.getStaticEffects().stream()
                .filter(LibraryNinjutsuEffect.class::isInstance)
                .map(LibraryNinjutsuEffect.class::cast)
                .findFirst()
                .orElse(null);
    }

    /** Returns the cards in {@code playerId}'s library that may be cast during that search. */
    public List<Card> librarySearchCastableCards(GameData gameData, UUID playerId) {
        List<Card> deck = gameData.playerDecks.get(playerId);
        if (deck == null) return List.of();
        return deck.stream().filter(this::isLibrarySearchCastableCard).toList();
    }

    /** Applies the controller of the most recently entered opposing Opposition Agent, if any. */
    public LibrarySearchParams applyOppositionAgentControl(GameData gameData, LibrarySearchParams params) {
        if (params.decisionPlayerId() != null
                || params.sourceCards() != null
                || (params.targetPlayerId() != null && !params.targetPlayerId().equals(params.playerId()))) {
            return params;
        }

        UUID controllerId = oppositionAgentControllerId(gameData, params.playerId());
        return controllerId == null ? params : params.withDecisionPlayerId(controllerId);
    }

    /**
     * Returns the controller of the most recently entered Opposition Agent controlled by an
     * opponent of {@code searcherId}, or {@code null} when no opposing Agent is on the battlefield.
     */
    public UUID oppositionAgentControllerId(GameData gameData, UUID searcherId) {
        UUID controllerId = null;
        long newestTimestamp = Long.MIN_VALUE;
        for (UUID battlefieldControllerId : gameData.orderedPlayerIds) {
            if (battlefieldControllerId.equals(searcherId)) {
                continue;
            }
            List<Permanent> battlefield = gameData.playerBattlefields.get(battlefieldControllerId);
            if (battlefield == null) {
                continue;
            }
            for (Permanent permanent : battlefield) {
                boolean isOppositionAgent = permanent.getCard().getStaticEffects().stream()
                        .anyMatch(OppositionAgentEffect.class::isInstance)
                        && !gameQueryService.hasLostAllAbilities(gameData, permanent);
                if (isOppositionAgent && permanent.getTimestamp() >= newestTimestamp) {
                    newestTimestamp = permanent.getTimestamp();
                    controllerId = battlefieldControllerId;
                }
            }
        }
        return controllerId;
    }

    /**
     * {@link #sendLibrarySearchToPlayer(GameData, BegunSearch, LibrarySearchParams, String, boolean, String)} logging
     * that the searcher searches the library.
     */
    public void sendLibrarySearchToPlayer(GameData gameData, BegunSearch begun, LibrarySearchParams params,
                                          String prompt, boolean canFailToFind) {
        sendLibrarySearchToPlayer(gameData, begun, params, plainText(prompt), canFailToFind);
    }

    /**
     * Presents the cards {@code params} offers from a begun search to its searcher. It never records: the search was
     * recorded as it began. Library cards outside the search's fixed cards (Aven Mindcensor's top cards) are not
     * offered; the handler is expected to have offered only {@link BegunSearch#searchableCards} already. The
     * completion path shuffles as {@code params.shuffleAfterSelection()} says.
     */
    public void sendLibrarySearchToPlayer(GameData gameData, BegunSearch begun, LibrarySearchParams params,
                                          String prompt, boolean canFailToFind, String logMessage) {
        sendLibrarySearchToPlayer(gameData, begun, params, plainText(prompt), canFailToFind, logMessage);
    }

    /** {@link #sendLibrarySearchToPlayer(GameData, BegunSearch, LibrarySearchParams, String, boolean)} with text. */
    public void sendLibrarySearchToPlayer(GameData gameData, BegunSearch begun, LibrarySearchParams params,
                                          GameText prompt, boolean canFailToFind) {
        String searcherName = gameData.playerIdToName.get(begun.searcherId());
        sendLibrarySearchToPlayer(gameData, begun, params, prompt, canFailToFind, begun.ownLibrary()
                ? searcherName + " searches their library."
                : searcherName + " searches " + gameData.playerIdToName.get(begun.libraryOwnerId()) + "'s library.");
    }

    /**
     * Presents a begun search with a prompt that may name a face-down permanent, rendered for the searcher
     * (CR 708.5, 708.6). {@code begun} is {@code null} for one of a library and a graveyard whose library can't be
     * searched: only the graveyard's cards are offered.
     */
    public void sendLibrarySearchToPlayer(GameData gameData, BegunSearch begun, LibrarySearchParams params,
                                          GameText prompt, boolean canFailToFind, String logMessage) {
        presentSearch(gameData, params.playerId(), params, prompt, canFailToFind, logMessage,
                begun == null ? Set.of() : begun.searchableCardIds == null ? null : begun.searchableCardIds(gameData));
    }

    /**
     * Presents a search's cards without recording it. {@code searchableCardIds} are the library cards the search can
     * find ({@code null}: all); a library card outside them is not offered, and when that leaves nothing of what was
     * offered the search finds nothing. Cards from other zones are kept.
     */
    private void presentSearch(GameData gameData, UUID playerId, LibrarySearchParams params,
                               GameText prompt, boolean canFailToFind, String logMessage,
                               Set<UUID> searchableCardIds) {
        UUID libraryOwnerId = params.targetPlayerId() != null ? params.targetPlayerId() : params.playerId();
        List<Card> searchedDeck = gameData.playerDecks.getOrDefault(libraryOwnerId, List.of());
        int topLimit = params.topLibraryCardLimit() > 0 ? params.topLibraryCardLimit() : Integer.MAX_VALUE;
        if (searchableCardIds != null || topLimit != Integer.MAX_VALUE) {
            Set<UUID> libraryCardIds = searchedDeck.stream().map(Card::getId)
                    .collect(java.util.stream.Collectors.toSet());
            List<Card> restricted = params.cards().stream()
                    .filter(card -> searchableCardIds == null || !libraryCardIds.contains(card.getId())
                            || searchableCardIds.contains(card.getId()))
                    .toList();
            if (topLimit != Integer.MAX_VALUE) {
                restricted = restrictToTopCards(gameData, libraryOwnerId, restricted, topLimit);
            }
            if (restricted.isEmpty() && !params.cards().isEmpty()) {
                // None of the cards the search can find match it: the player searched but found nothing.
                gameLogService.append(gameData, GameLog.text(logMessage));
                if (params.shuffleAfterSelection()) {
                    LibraryShuffleHelper.shuffleLibrary(gameData, libraryOwnerId);
                }
                int searchedCount = Math.min(topLimit,
                        searchableCardIds == null ? searchedDeck.size() : searchableCardIds.size());
                String searcherName = gameData.playerIdToName.get(params.playerId());
                gameLogService.append(gameData, GameLog.text(
                        searcherName + " finds no matching card among the top " + searchedCount
                                + " cards."
                                + (params.shuffleAfterSelection() ? " Library is shuffled." : "")));
                return;
            }
            params = params.withCards(restricted);
        }

        PendingInteraction.LibrarySearch offered = withCastableCards(gameData,
                new PendingInteraction.LibrarySearch(params, prompt, canFailToFind), searchableCardIds);
        prompt = offered.messagePrompt();
        params = applyOppositionAgentControl(gameData, offered.params());

        // The bottom card is offered only when the search reaches it: Aven Mindcensor's top cards may leave it out.
        List<Card> searcherDeck = gameData.playerDecks.getOrDefault(playerId, List.of());
        boolean bottomCardSearched = searcherDeck.size() <= topLimit
                && (searchableCardIds == null || searcherDeck.isEmpty()
                || searchableCardIds.contains(searcherDeck.getLast().getId()));
        if (reverseMiracleSupport != null && bottomCardSearched
                && reverseMiracleSupport.offerBeforeSearch(gameData, playerId, params,
                prompt, canFailToFind, logMessage)) {
            return;
        }

        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                params, prompt, canFailToFind));

        gameLogService.append(gameData, GameLog.text(logMessage));
    }

    /**
     * {@code search} also offering the cards of the searcher's own library they may cast while searching, of those in
     * {@code searchableCardIds} ({@code null}: all). They aren't offered while an Opposition Agent's player makes the
     * search's choices: that player can't have the searcher find a card the search doesn't ask for (its ruling).
     */
    private PendingInteraction.LibrarySearch withCastableCards(GameData gameData, PendingInteraction.LibrarySearch search,
                                                               Set<UUID> searchableCardIds) {
        LibrarySearchParams params = search.params();
        if (!params.libraryOwnerId().equals(params.playerId()) || params.sourceCards() != null
                || agentDecides(gameData, params)) {
            return search;
        }
        params = params.withAllowCastFromLibraryWhileSearching(true);
        Set<UUID> offeredIds = params.cards().stream().map(Card::getId).collect(java.util.stream.Collectors.toSet());
        List<Card> castable = librarySearchCastableCards(gameData, params.playerId()).stream()
                .filter(card -> searchableCardIds == null || searchableCardIds.contains(card.getId()))
                .toList();
        if (params.topLibraryCardLimit() > 0) {
            castable = restrictToTopCards(gameData, params.playerId(), castable, params.topLibraryCardLimit());
        }
        Set<UUID> foundIds = params.found().stream().map(Card::getId).collect(java.util.stream.Collectors.toSet());
        castable = castable.stream()
                .filter(card -> !offeredIds.contains(card.getId()) && !foundIds.contains(card.getId())).toList();
        if (castable.isEmpty()) {
            return new PendingInteraction.LibrarySearch(params, search.messagePrompt(), search.messageCanFailToFind());
        }
        List<Card> cards = new ArrayList<>(params.cards());
        cards.addAll(castable);
        GameText prompt = search.messagePrompt() == null ? GameText.empty() : search.messagePrompt();
        return new PendingInteraction.LibrarySearch(
                params.withCards(cards).withCastOnlyCardIds(
                        castable.stream().map(Card::getId).collect(java.util.stream.Collectors.toSet())),
                GameText.builder().append(prompt)
                        .text(" You may also cast a card with a library-search permission.").build(),
                search.messageCanFailToFind());
    }

    /**
     * Offers the next pick of a search that has begun, with the cards that may be cast while searching, to an opposing
     * Opposition Agent's player if there is one: {@code params} are at the part to pick for.
     */
    public void offerPick(GameData gameData, LibrarySearchParams params, String prompt) {
        StackEntry resolving = resolvingEntry(gameData);
        LibrarySearchScope scope = resolving == null ? null
                : resolving.begunLibrarySearch(params.playerId(), params.libraryOwnerId());
        interactionHandlerRegistry.begin(gameData, withCastableCards(gameData, new PendingInteraction.LibrarySearch(
                applyOppositionAgentControl(gameData, params), prompt, params.canFailToFind()),
                scope == null ? null : scope.searchableCardIds()));
    }

    /**
     * The strictest "search only the top N cards" limit imposed on {@code searchingPlayerId} by an
     * {@link OpponentSearchesTopCardsInsteadEffect} (Aven Mindcensor) that one of their opponents
     * controls, or {@link Integer#MAX_VALUE} when none applies. A player's own copy never limits
     * their own searches — the effect only cares about opponents.
     */
    public int opponentSearchTopCardsLimit(GameData gameData, UUID searchingPlayerId) {
        int limit = Integer.MAX_VALUE;
        for (GameQueryService.ActiveStaticEffect<OpponentSearchesTopCardsInsteadEffect> active
                : gameQueryService.activeStaticEffects(gameData, OpponentSearchesTopCardsInsteadEffect.class)) {
            if (!active.controllerId().equals(searchingPlayerId)) {
                limit = Math.min(limit, active.effect().count());
            }
        }
        return limit;
    }

    /**
     * Narrows {@code candidates} to only the cards that are among the top {@code limit} cards of
     * {@code libraryOwnerId}'s library, preserving candidate order. Uses reference identity so a
     * duplicate-named card deeper in the library is not wrongly treated as searchable.
     */
    private List<Card> restrictToTopCards(GameData gameData, UUID libraryOwnerId, List<Card> candidates, int limit) {
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
        if (deck == null || deck.isEmpty()) return candidates;
        List<Card> top = deck.subList(0, Math.min(limit, deck.size()));
        Set<Card> topCards = Collections.newSetFromMap(new IdentityHashMap<>());
        topCards.addAll(top);
        return candidates.stream().filter(topCards::contains).toList();
    }

    /** Whether the search is stopped (logged); the owner's library is then shuffled when {@code shuffleWhenPrevented}. */
    private boolean isSearchPrevented(GameData gameData, UUID searchingPlayerId, UUID libraryOwnerId,
                                      boolean shuffleWhenPrevented, UUID causingControllerId) {
        if (checkSearchRestriction(gameData, searchingPlayerId, libraryOwnerId, causingControllerId)) return false;
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
        if (shuffleWhenPrevented && deck != null) {
            LibraryShuffleHelper.shuffleLibrary(gameData, libraryOwnerId);
        }
        return true;
    }

    /** {@code text} as text that names no object, or null for none. */
    private static GameText plainText(String text) {
        return text == null ? null : GameText.plain(text);
    }
}
