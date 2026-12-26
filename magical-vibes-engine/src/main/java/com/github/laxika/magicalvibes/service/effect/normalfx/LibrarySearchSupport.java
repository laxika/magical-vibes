package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp.SameNamePickQueue;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.LibrarySearchScope;
import com.github.laxika.magicalvibes.model.PendingEachPlayerLibraryExile;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.StackEntry;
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
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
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
                .filter(card -> card.hasAllCardNames() || withinManaValue(gameData, limits, card, manaValueLeft))
                .filter(card -> found.stream().allMatch(other -> together(gameData, limits, card, other, libraryOwnerId)))
                .toList();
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
                    "Search your library for a card, then shuffle and put that card on top.",
                    false,
                    false,
                    LibrarySearchDestination.TOP_OF_LIBRARY,
                    followUp.withRemainingTargetPlayerTopSearches(remaining));
            if (started) {
                return true;
            }
        }
        return false;
    }

    /**
     * Starts the next pending "search for a card with the same name and put it onto the battlefield"
     * pick from the follow-up's same-name queue (Clarion Ultimatum, Doubling Chant). Each queue entry
     * is one permanent's name; the queue's own destination and creature-only restriction apply to
     * every pick, and the advanced remainder rides the begun search. Names with no matching card in
     * the library are skipped. A queue may also identify a different library owner and battlefield
     * controller, as used by Dichotomancy. The queue is one search begun by {@link #startSameNamePicks},
     * which fixes the library cards it can find; every pick is offered within those cards and none is
     * checked or recorded again. Returns true if a pick was offered, false if the queue is exhausted,
     * absent or not part of a begun search.
     */
    public boolean startNextSameNamePick(GameData gameData, UUID playerId, LibrarySearchFollowUp followUp) {
        SameNamePickQueue queue = followUp.remainingSameNamePicks();
        if (queue == null || queue.searchableCardIds() == null) return false;

        UUID libraryOwnerId = queue.libraryOwnerId() != null ? queue.libraryOwnerId() : playerId;

        boolean tapped = queue.destination() == LibrarySearchDestination.BATTLEFIELD_TAPPED;
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
        List<String> remaining = new ArrayList<>(queue.names());
        while (!remaining.isEmpty()) {
            String name = remaining.remove(0);
            if (deck == null || deck.isEmpty()) {
                return false;
            }
            List<Card> matches = deck.stream()
                    .filter(card -> !queue.selectedCards().contains(card))
                    .filter(card -> card.hasName(name))
                    .filter(card -> !queue.creatureOnly()
                            || gameQueryService.cardHasType(card, CardType.CREATURE, gameData))
                    .filter(card -> queue.searchableCardIds().contains(card.getId()))
                    .toList();
            if (matches.isEmpty()) {
                continue;
            }
            String libraryDescription = queue.libraryOwnerId() == null
                    ? "your library" : gameData.playerIdToName.get(libraryOwnerId) + "'s library";
            String prompt = (queue.optional() ? "You may search " : "Search ") + libraryDescription + " for a "
                    + (queue.creatureOnly() ? "creature card" : "card")
                    + " named " + name + " and put it onto the battlefield" + (tapped ? " tapped." : ".");
            LibrarySearchParams params = LibrarySearchParams.builder(playerId, new ArrayList<>(matches))
                    .targetPlayerId(queue.libraryOwnerId())
                    .canFailToFind(true)
                    .limits(SearchLimits.matching(new CardNamedPredicate(name)))
                    .destination(queue.destination())
                    .battlefieldControllerId(queue.battlefieldControllerId())
                    .shuffleAfterSelection(false)
                    .followUp(followUp.withRemainingSameNamePicks(queue.withNames(remaining)))
                    .build();
            String logMessage = gameData.playerIdToName.get(playerId) + " searches "
                    + libraryDescription.replace("your", "their") + ".";
            presentSearch(gameData, playerId, params, GameText.plain(prompt), true, logMessage,
                    queue.searchableCardIds());
            return true;
        }
        return false;
    }

    /**
     * Offers the first pick of a begun simultaneous same-name search (Doubling Chant, Clarion Ultimatum,
     * Dichotomancy): every pick is of this one search, so the queue is fixed to the cards it can find and
     * {@link #startNextSameNamePick} offers the picks within them. Returns false when no name has a match.
     */
    public boolean startSameNamePicks(GameData gameData, BegunSearch begun, LibrarySearchFollowUp followUp) {
        SameNamePickQueue queue = followUp.remainingSameNamePicks();
        if (queue == null) return false;
        return startNextSameNamePick(gameData, begun.searcherId(), followUp.withRemainingSameNamePicks(
                queue.withSearchableCardIds(begun.searchableCardIds(gameData))));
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
     * Starts the to-hand picks of {@code begun}, one search of the searcher's own library for several cards (CR
     * 701.23h): every pick stays within the cards the search could find as it began. Returns false when no pick has a
     * match; the library has then been shuffled.
     */
    public boolean startSingleSearchToHandPicks(GameData gameData, BegunSearch begun,
                                               LibrarySearchFollowUp followUp) {
        Set<UUID> searchableCardIds = begun.searchableCardIds(gameData);
        return startNextToHandPick(gameData, begun.searcherId(), followUp.withRemainingToHandPicks(
                followUp.remainingToHandPicks().stream()
                        .map(pick -> pick.withinSingleSearch(searchableCardIds)).toList()));
    }

    /**
     * Starts the next "search for a card matching the queued descriptor, reveal it, put it into your
     * hand" pick from the follow-up's queue (a colour for Conflux, a subtype for Gem of Becoming, a
     * description of Nissa's Encouragement or Journey for the Elixir). Each queue entry is one
     * descriptor, searched in order; the advanced remainder rides the begun search. A descriptor that
     * also searches the graveyard offers its matches there too and must find one when there is one
     * (CR 701.23b). Descriptors with no matching card left are skipped without shuffling. When the
     * queue is exhausted the library is shuffled once (the single shuffle for the whole search) and
     * false is returned; returns true if a pick was offered, false if no descriptor remains to
     * search. Every pick is of one begun search ({@link #startSingleSearchToHandPicks}, or a handler
     * that fixed the picks to {@link BegunSearch#searchableCardIds}): it stays within those card ids
     * and is not checked or recorded again.
     */
    public boolean startNextToHandPick(GameData gameData, UUID playerId, LibrarySearchFollowUp followUp) {
        List<Card> deck = gameData.playerDecks.get(playerId);
        String playerName = gameData.playerIdToName.get(playerId);
        List<LibrarySearchFollowUp.ToHandPick> remaining = new ArrayList<>(followUp.remainingToHandPicks());
        while (!remaining.isEmpty()) {
            LibrarySearchFollowUp.ToHandPick pick = remaining.remove(0);
            List<Card> matches = new ArrayList<>(deck == null ? List.of()
                    : deck.stream()
                            .filter(card -> pick.searchableCardIds().contains(card.getId()))
                            .filter(card -> matchesToHandPick(gameData, playerId, card, pick)).toList());
            // A card in the graveyard, a public zone, has to be found (CR 701.23b).
            boolean canFailToFind = true;
            if (pick.includeGraveyard()) {
                List<Card> graveyardMatches = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                        .filter(card -> matchesToHandPick(gameData, playerId, card, pick))
                        .toList();
                matches.addAll(graveyardMatches);
                canFailToFind = graveyardMatches.isEmpty();
            }
            if (matches.isEmpty()) {
                continue;
            }
            String prompt;
            String logMsg;
            String searched = pick.includeGraveyard() ? "library and graveyard" : "library";
            var builder = LibrarySearchParams.builder(playerId, new ArrayList<>(matches))
                    .reveals(true)
                    .canFailToFind(canFailToFind)
                    .destination(LibrarySearchDestination.HAND)
                    .shuffleAfterSelection(remaining.isEmpty())
                    .followUp(followUp.withRemainingToHandPicks(remaining));
            if (pick.cardName() != null) {
                builder.limits(SearchLimits.matching(new CardNamedPredicate(pick.cardName())));
                prompt = "Search your " + searched + " for a card named " + pick.cardName()
                        + " to reveal and put into your hand.";
                logMsg = playerName + " searches their " + searched + " for a card named " + pick.cardName() + ".";
            } else {
                String descriptor = pick.describe();
                prompt = "Search your " + searched + " for " + descriptor + " to reveal and put into your hand.";
                logMsg = playerName + " searches their " + searched + " for " + descriptor + ".";
            }
            presentSearch(gameData, playerId, builder.build(), GameText.plain(prompt), canFailToFind, logMsg,
                    pick.searchableCardIds());
            return true;
        }

        // Every descriptor has been searched; the single shuffle for the whole search happens now.
        if (deck != null) {
            LibraryShuffleHelper.shuffleLibrary(gameData, playerId);
        }
        gameLogService.append(gameData, GameLog.text(playerName + "'s library is shuffled."));
        return false;
    }

    /**
     * Starts the picks of {@code begun}, one search of the searcher's own library for a card of each of
     * {@code subtypes} (and of {@code requiredType} when non-null) that are put onto the battlefield together
     * (Gaea's Balance). Every pick stays within the cards the search could find as it began. Returns true if a pick
     * was begun. Otherwise nothing can be found: the search ends with the library shuffled and false is returned.
     */
    public boolean startSubtypeToBattlefieldPicks(GameData gameData, BegunSearch begun,
                                                  List<com.github.laxika.magicalvibes.model.CardSubtype> subtypes,
                                                  CardType requiredType, LibrarySearchDestination destination) {
        UUID playerId = begun.searcherId();
        if (startNextSubtypeToBattlefieldPick(gameData, playerId, LibrarySearchFollowUp.subtypeToBattlefieldPicks(
                subtypes, requiredType, destination, begun.searchableCardIds(gameData)))) {
            return true;
        }
        endSearch(gameData, begun, true, gameData.playerIdToName.get(playerId)
                + " searches their library and finds no matching cards. Library is shuffled.");
        return false;
    }

    /**
     * Starts the picks of {@code begun}, one search of the searcher's own library for a card of each of
     * {@code colors}, all put into {@code destination} together after the last pick (Lotuslight Dancers). Every pick
     * stays within the cards the search could find as it began. A multicoloured card may fill any one colour but only
     * one. Returns true if a pick was begun. Otherwise nothing can be found: the search ends with the library
     * shuffled and false is returned.
     */
    public boolean startColorPicks(GameData gameData, BegunSearch begun, List<CardColor> colors,
                                   LibrarySearchDestination destination) {
        UUID playerId = begun.searcherId();
        if (startNextSubtypeToBattlefieldPick(gameData, playerId,
                LibrarySearchFollowUp.colorPicks(colors, destination, begun.searchableCardIds(gameData)))) {
            return true;
        }
        endSearch(gameData, begun, true, gameData.playerIdToName.get(playerId)
                + " searches their library and finds no matching cards. Library is shuffled.");
        return false;
    }

    /**
     * Offers the next pick of the follow-up's {@link LibrarySearchFollowUp.SubtypeToBattlefieldPickQueue},
     * skipping subtypes with no unselected matching card among the search's cards. Returns false
     * once no pick remains; the caller then puts the selected cards onto the battlefield and
     * shuffles.
     */
    public boolean startNextSubtypeToBattlefieldPick(GameData gameData, UUID playerId,
                                                     LibrarySearchFollowUp followUp) {
        LibrarySearchFollowUp.SubtypeToBattlefieldPickQueue queue = followUp.subtypeToBattlefieldPicks();
        if (queue == null) return false;
        List<Card> deck = gameData.playerDecks.getOrDefault(playerId, List.of());
        Set<UUID> selectedIds = queue.selectedCards().stream()
                .map(Card::getId).collect(java.util.stream.Collectors.toSet());
        List<com.github.laxika.magicalvibes.model.CardSubtype> remaining = new ArrayList<>(queue.remainingSubtypes());
        while (!remaining.isEmpty()) {
            com.github.laxika.magicalvibes.model.CardSubtype subtype = remaining.removeFirst();
            List<Card> matches = deck.stream()
                    .filter(card -> queue.searchableCardIds().contains(card.getId()))
                    .filter(card -> !selectedIds.contains(card.getId()))
                    .filter(card -> card.getSubtypes().contains(subtype))
                    .filter(card -> queue.requiredType() == null
                            || gameQueryService.cardHasType(card, queue.requiredType(), gameData))
                    .toList();
            if (matches.isEmpty()) {
                continue;
            }
            String descriptor = subtype.getDisplayName()
                    + (queue.requiredType() == null ? "" : " " + queue.requiredType().getDisplayName().toLowerCase());
            String playerName = gameData.playerIdToName.get(playerId);
            presentSearch(gameData, playerId,
                    LibrarySearchParams.builder(playerId, new ArrayList<>(matches))
                            .canFailToFind(true)
                            .destination(queue.destination())
                            .shuffleAfterSelection(false)
                            .followUp(followUp.withSubtypeToBattlefieldPicks(queue.withRemainingSubtypes(remaining)))
                            .build(),
                    GameText.plain("Search your library for a " + descriptor + " card to put onto the battlefield."),
                    true,
                    playerName + " searches their library for a " + descriptor + " card.",
                    queue.searchableCardIds());
            return true;
        }
        List<CardColor> remainingColors = new ArrayList<>(queue.remainingColors());
        while (!remainingColors.isEmpty()) {
            CardColor color = remainingColors.removeFirst();
            List<Card> matches = deck.stream()
                    .filter(card -> queue.searchableCardIds().contains(card.getId()))
                    .filter(card -> !selectedIds.contains(card.getId()))
                    .filter(card -> gameQueryService.getEffectiveCardColors(gameData, card).contains(color))
                    .filter(card -> queue.requiredType() == null
                            || gameQueryService.cardHasType(card, queue.requiredType(), gameData))
                    .toList();
            if (matches.isEmpty()) {
                continue;
            }
            String descriptor = color.name().toLowerCase();
            String playerName = gameData.playerIdToName.get(playerId);
            String destinationText = queue.destination() == LibrarySearchDestination.GRAVEYARD
                    ? "into your graveyard" : "onto the battlefield";
            presentSearch(gameData, playerId,
                    LibrarySearchParams.builder(playerId, new ArrayList<>(matches))
                            .canFailToFind(true)
                            .destination(queue.destination())
                            .shuffleAfterSelection(false)
                            .followUp(followUp.withSubtypeToBattlefieldPicks(
                                    queue.withRemainingSubtypes(List.of()).withRemainingColors(remainingColors)))
                            .build(),
                    GameText.plain("Search your library for a " + descriptor + " card to put " + destinationText + "."),
                    true,
                    playerName + " searches their library for a " + descriptor + " card.",
                    queue.searchableCardIds());
            return true;
        }
        return false;
    }

    /** Whether {@code card} is one {@code pick} asks for: the card named, or a card its filter matches. */
    private boolean matchesToHandPick(GameData gameData, UUID playerId, Card card,
                                      LibrarySearchFollowUp.ToHandPick pick) {
        if (pick.cardName() != null) {
            return card.hasName(pick.cardName());
        }
        return predicateEvaluationService.matchesCardPredicate(card, pick.filter(), null, gameData, playerId);
    }

    /**
     * Unified library search skeleton: check restriction -> get deck -> filter -> handle no matches ->
     * begin interaction -> send message -> log. Returns true if the search was initiated, false otherwise.
     */
    public boolean performLibrarySearch(
            GameData gameData,
            UUID controllerId,
            Predicate<Card> filter,
            String noMatchDescription,
            String prompt,
            boolean reveals,
            boolean canFailToFind,
            LibrarySearchDestination destination) {
        return performLibrarySearch(gameData, controllerId, filter, noMatchDescription, prompt,
                reveals, canFailToFind, destination, LibrarySearchFollowUp.NONE);
    }

    public boolean performLibrarySearch(
            GameData gameData,
            UUID controllerId,
            Predicate<Card> filter,
            String noMatchDescription,
            String prompt,
            boolean reveals,
            boolean canFailToFind,
            LibrarySearchDestination destination,
            LibrarySearchFollowUp followUp) {
        return performLibrarySearch(gameData, controllerId, filter, noMatchDescription, prompt,
                reveals, canFailToFind, destination, followUp, null);
    }

    /**
     * @param attachToPermanentId when non-null (paired with
     *        {@link LibrarySearchDestination#BATTLEFIELD_ATTACHED_TO_PERMANENT}), the found card
     *        enters the battlefield attached to that permanent.
     */
    public boolean performLibrarySearch(
            GameData gameData,
            UUID controllerId,
            Predicate<Card> filter,
            String noMatchDescription,
            String prompt,
            boolean reveals,
            boolean canFailToFind,
            LibrarySearchDestination destination,
            LibrarySearchFollowUp followUp,
            UUID attachToPermanentId) {
        return performLibrarySearch(gameData, controllerId, filter, noMatchDescription, prompt,
                reveals, canFailToFind, destination, followUp, attachToPermanentId, null);
    }

    public boolean performLibrarySearch(
            GameData gameData,
            UUID controllerId,
            Predicate<Card> filter,
            String noMatchDescription,
            String prompt,
            boolean reveals,
            boolean canFailToFind,
            LibrarySearchDestination destination,
            LibrarySearchFollowUp followUp,
            UUID attachToPermanentId,
            Integer mayCastManaValueAtMost) {
        return performLibrarySearch(gameData, controllerId, filter, noMatchDescription, prompt,
                reveals, canFailToFind, destination, followUp, attachToPermanentId,
                mayCastManaValueAtMost, true);
    }

    /**
     * The whole of a search of {@code controllerId}'s own library: it begins (a prevented search shuffles when
     * {@code shuffleAfterSelection}), ends without a choice when the library is empty or none of its searchable cards
     * matches, and otherwise offers the matches. Returns true when the matches were offered.
     */
    public boolean performLibrarySearch(
            GameData gameData,
            UUID controllerId,
            Predicate<Card> filter,
            String noMatchDescription,
            String prompt,
            boolean reveals,
            boolean canFailToFind,
            LibrarySearchDestination destination,
            LibrarySearchFollowUp followUp,
            UUID attachToPermanentId,
            Integer mayCastManaValueAtMost,
            boolean shuffleAfterSelection) {
        return performLibrarySearch(gameData, controllerId, filter, noMatchDescription, plainText(prompt),
                reveals, canFailToFind, destination, followUp, attachToPermanentId, mayCastManaValueAtMost,
                shuffleAfterSelection);
    }

    /**
     * {@link #performLibrarySearch(GameData, UUID, Predicate, String, String, boolean, boolean,
     * LibrarySearchDestination, LibrarySearchFollowUp, UUID, Integer, boolean)} with a prompt that may name a
     * face-down permanent, rendered for the searcher (CR 708.5, 708.6).
     */
    public boolean performLibrarySearch(
            GameData gameData,
            UUID controllerId,
            Predicate<Card> filter,
            String noMatchDescription,
            GameText prompt,
            boolean reveals,
            boolean canFailToFind,
            LibrarySearchDestination destination,
            LibrarySearchFollowUp followUp,
            UUID attachToPermanentId,
            Integer mayCastManaValueAtMost,
            boolean shuffleAfterSelection) {
        BegunSearch begun = beginSearch(gameData, controllerId, shuffleAfterSelection);
        if (begun == null) return false;

        List<Card> deck = gameData.playerDecks.get(controllerId);
        String playerName = gameData.playerIdToName.get(controllerId);
        String shuffled = shuffleAfterSelection ? " Library is shuffled." : "";

        if (deck == null || deck.isEmpty()) {
            endSearch(gameData, begun, shuffleAfterSelection,
                    playerName + " searches their library but it is empty." + shuffled);
            return false;
        }

        List<Card> matchingCards = begun.searchableCards(gameData).stream()
                .filter(card -> card.hasAllCardNames() || filter == null || filter.test(card))
                .toList();

        if (matchingCards.isEmpty()) {
            endSearch(gameData, begun, shuffleAfterSelection,
                    playerName + " searches their library but finds no " + noMatchDescription + "." + shuffled);
            log.info("Game {} - {} searches library, no {} found", gameData.id, playerName, noMatchDescription);
            return false;
        }

        sendLibrarySearchToPlayer(gameData, begun, LibrarySearchParams.builder(controllerId, matchingCards)
                .reveals(reveals)
                .canFailToFind(canFailToFind)
                .prompt(prompt == null ? null : prompt.renderPublic())
                .destination(destination)
                .shuffleAfterSelection(shuffleAfterSelection)
                .followUp(followUp)
                .attachToPermanentId(attachToPermanentId)
                .mayCastManaValueAtMost(mayCastManaValueAtMost)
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
                || params.sourceSideboard()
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
     * (CR 708.5, 708.6).
     */
    public void sendLibrarySearchToPlayer(GameData gameData, BegunSearch begun, LibrarySearchParams params,
                                          GameText prompt, boolean canFailToFind, String logMessage) {
        presentSearch(gameData, begun.searcherId(), params, prompt, canFailToFind, logMessage,
                begun.searchableCardIds == null ? null : begun.searchableCardIds(gameData));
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

        // A card the search would let its searcher cast is not offered while an Opposition Agent's player makes the
        // search's choices: that player can't have the searcher find a card the search doesn't ask for (its ruling).
        boolean ownLibrarySearch = (params.targetPlayerId() == null || params.targetPlayerId().equals(playerId))
                && !params.sourceSideboard()
                && params.sourceCards() == null
                && applyOppositionAgentControl(gameData, params).decisionPlayerId() == null;
        if (ownLibrarySearch) {
            params = params.withAllowCastFromLibraryWhileSearching(true);
            List<Card> castableCards = librarySearchCastableCards(gameData, playerId);
            if (searchableCardIds != null) {
                castableCards = castableCards.stream()
                        .filter(card -> searchableCardIds.contains(card.getId())).toList();
            }
            if (topLimit != Integer.MAX_VALUE) {
                castableCards = restrictToTopCards(gameData, playerId, castableCards, topLimit);
            }
            if (!castableCards.isEmpty()) {
                Set<UUID> existingCardIds = params.cards().stream().map(Card::getId).collect(java.util.stream.Collectors.toSet());
                List<Card> cards = new ArrayList<>(params.cards());
                castableCards.stream()
                        .filter(card -> !existingCardIds.contains(card.getId()))
                        .forEach(cards::add);
                if (cards.size() > params.cards().size()) {
                    Set<UUID> castOnlyCardIds = castableCards.stream().map(Card::getId)
                            .filter(id -> !existingCardIds.contains(id))
                            .collect(java.util.stream.Collectors.toSet());
                    params = params.withCards(cards).withCastOnlyCardIds(castOnlyCardIds);
                    prompt = GameText.builder().append(prompt == null ? GameText.empty() : prompt)
                            .text(" You may also cast a card with a library-search permission.").build();
                }
            }
        }

        params = applyOppositionAgentControl(gameData, params);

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

        interactionHandlerRegistry.begin(gameData, new com.github.laxika.magicalvibes.model.PendingInteraction.LibrarySearch(
                params, prompt, canFailToFind));

        gameLogService.append(gameData, GameLog.text(logMessage));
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
