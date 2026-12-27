package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import lombok.With;

import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

/**
 * Carry-over work attached to a {@link PendingInteraction.LibrarySearch} (via
 * {@link LibrarySearchParams#followUp()}) and performed (or continued) when the search
 * completes. Replaces the per-mechanic {@code pending*} fields {@code GameData} used to hold:
 * the each-player basic-land pair is the APNAP remainder of an "each player searches for a basic
 * land" flow (Field of Ruin), advanced after each player's search resolves;
 * {@code remainingTargetPlayerTopSearches} is the remainder of a search where each of several
 * targeted players searches their own library for a card and puts it on top (Scheming Symmetry);
 * {@code opponentExileChoice} prompts the opponent after the Distant Memories exile;
 * {@code imprintSourcePermanentId} receives the imprinted card when the face-down exile completes;
 * {@code secondBoundedPick} begins the next bounded pick (may reveal a card of its type or
 * subtype from the same looked-at cards to hand, then dispose the rest) after the prior pick
 * resolves — Gift of the Gargantuan, Benefaction of Rhonas, and Kaalia, Zenith Seeker;
 * {@code basicLandSearchQueue} is the APNAP remainder of a per-player "each player may search for
 * up to X [basic land] cards and put them onto the battlefield or into their hand" flow (Natural Balance, Veteran
 * Explorer, Weird Harvest; the queue's filter says which cards) plus the forced land sacrifices to perform once every search has resolved (Natural
 * Balance only; the list is empty when the flow has no sacrifice half).
 */
@With
public record LibrarySearchFollowUp(PendingOpponentExileChoice opponentExileChoice,
                                    UUID imprintSourcePermanentId,
                                    List<UUID> remainingTargetPlayerTopSearches,
                                    SecondBoundedPick secondBoundedPick,
                                    BasicLandSearchQueue basicLandSearchQueue,
                                    SelectedCardFollowUp selectedCardFollowUp) {

    public record SelectedCardFollowUp(CardPredicate predicate, CardEffect effect) {
    }

    /**
     * State for the second of two bounded picks: the card {@code type}, {@code subtype}, or custom
     * {@code predicate} still to be offered and where the unchosen looked-at cards go once it
     * resolves ({@code restToGraveyard} true = graveyard, false = bottom of the library).
     */
    public record SecondBoundedPick(CardType type, boolean restToGraveyard, CardSubtype subtype,
                                    List<CardSubtype> remainingSubtypes, boolean randomRest,
                                    LibrarySearchDestination destination,
                                    CardPredicate predicate,
                                    String prompt,
                                    List<PredicatePick> remainingPredicatePicks) {

        public record PredicatePick(CardPredicate predicate, String prompt) {
        }

        public SecondBoundedPick(CardType type, boolean restToGraveyard, CardSubtype subtype,
                                 List<CardSubtype> remainingSubtypes, boolean randomRest,
                                 LibrarySearchDestination destination) {
            this(type, restToGraveyard, subtype, remainingSubtypes, randomRest, destination, null, null, List.of());
        }

        public SecondBoundedPick {
            remainingSubtypes = List.copyOf(remainingSubtypes);
            remainingPredicatePicks = List.copyOf(remainingPredicatePicks);
        }

        public static SecondBoundedPick subtype(CardSubtype subtype, List<CardSubtype> remaining,
                                                boolean randomRest, LibrarySearchDestination destination) {
            return new SecondBoundedPick(null, false, subtype, remaining, randomRest, destination);
        }

        public static SecondBoundedPick terminal(boolean randomRest) {
            return terminal(randomRest, LibrarySearchDestination.HAND);
        }

        public static SecondBoundedPick terminal(boolean randomRest, LibrarySearchDestination destination) {
            return new SecondBoundedPick(null, false, null, List.of(), randomRest, destination);
        }

        public static SecondBoundedPick predicate(CardPredicate predicate, String prompt,
                                                  boolean randomRest,
                                                  LibrarySearchDestination destination) {
            return predicate(predicate, prompt, randomRest, destination, List.of());
        }

        public static SecondBoundedPick predicate(CardPredicate predicate, String prompt,
                                                  boolean randomRest,
                                                  LibrarySearchDestination destination,
                                                  List<PredicatePick> remainingPredicatePicks) {
            return new SecondBoundedPick(null, false, null, List.of(), randomRest, destination, predicate, prompt,
                    remainingPredicatePicks);
        }
    }

    /** One player's "may search for up to {@code count} basic land cards" pick. */
    public record BasicLandsPick(UUID playerId, int count, boolean enterTapped) {

        public BasicLandsPick(UUID playerId, int count) {
            this(playerId, count, false);
        }
    }

    /** A chosen basic land that remains in its library until the shared entry instruction. */
    public record DeferredBasicLand(Card card, UUID libraryOwnerId, UUID battlefieldControllerId,
                                   boolean enterTapped) {
    }

    /**
     * The carry-over of an each-player basic-land search: the APNAP-ordered picks still to be
     * offered, and the forced land sacrifices to run once the last pick has resolved (empty unless
     * the flow has a sacrifice half, as Natural Balance does). With {@code leavesLibrariesUnshuffled} no library is
     * shuffled, not even one whose search was prevented: a later step shuffles each searcher's library once.
     */
    public record BasicLandSearchQueue(List<BasicLandsPick> remainingPicks,
                                      List<PendingForcedSacrifice> sacrifices,
                                      boolean shuffleAfterQueue,
                                      List<UUID> searchedPlayerIds,
                                      boolean destinationToHand, boolean optionalSearch,
                                      boolean enterAfterAllSearches,
                                      List<DeferredBasicLand> selectedLands,
                                      CardPredicate filter,
                                      boolean leavesLibrariesUnshuffled) {

        public BasicLandSearchQueue(List<BasicLandsPick> remainingPicks,
                                    List<PendingForcedSacrifice> sacrifices,
                                    boolean shuffleAfterQueue, List<UUID> searchedPlayerIds,
                                    boolean destinationToHand, boolean optionalSearch) {
            this(remainingPicks, sacrifices, shuffleAfterQueue, searchedPlayerIds,
                    destinationToHand, optionalSearch, false, List.of(), null, false);
        }

        public BasicLandSearchQueue(List<BasicLandsPick> remainingPicks,
                                    List<PendingForcedSacrifice> sacrifices,
                                    boolean shuffleAfterQueue, List<UUID> searchedPlayerIds,
                                    boolean destinationToHand) {
            this(remainingPicks, sacrifices, shuffleAfterQueue, searchedPlayerIds, destinationToHand, true);
        }

        public BasicLandSearchQueue withOptionalSearch(boolean optional) {
            return new BasicLandSearchQueue(remainingPicks, sacrifices, shuffleAfterQueue,
                    searchedPlayerIds, destinationToHand, optional, enterAfterAllSearches, selectedLands, filter,
                    leavesLibrariesUnshuffled);
        }

        public BasicLandSearchQueue deferBattlefieldEntry() {
            return new BasicLandSearchQueue(remainingPicks, sacrifices, shuffleAfterQueue,
                    searchedPlayerIds, destinationToHand, optionalSearch, true, selectedLands, filter,
                    leavesLibrariesUnshuffled);
        }

        public BasicLandSearchQueue withSelectedLand(DeferredBasicLand selected) {
            List<DeferredBasicLand> updated = new java.util.ArrayList<>(selectedLands);
            updated.add(selected);
            return new BasicLandSearchQueue(remainingPicks, sacrifices, shuffleAfterQueue,
                    searchedPlayerIds, destinationToHand, optionalSearch, enterAfterAllSearches, updated, filter,
                    leavesLibrariesUnshuffled);
        }

        public BasicLandSearchQueue(List<BasicLandsPick> remainingPicks,
                                    List<PendingForcedSacrifice> sacrifices,
                                    boolean shuffleAfterQueue) {
            this(remainingPicks, sacrifices, shuffleAfterQueue, List.of(), false);
        }

        public BasicLandSearchQueue {
            remainingPicks = List.copyOf(remainingPicks);
            sacrifices = List.copyOf(sacrifices);
            searchedPlayerIds = List.copyOf(searchedPlayerIds);
            selectedLands = List.copyOf(selectedLands);
            filter = filter == null ? CardPredicateUtils.basicLand() : filter;
        }

        /** The queue searching for cards matching {@code searchedFor} instead of basic land cards. */
        public BasicLandSearchQueue withFilter(CardPredicate searchedFor) {
            return new BasicLandSearchQueue(remainingPicks, sacrifices, shuffleAfterQueue, searchedPlayerIds,
                    destinationToHand, optionalSearch, enterAfterAllSearches, selectedLands, searchedFor,
                    leavesLibrariesUnshuffled);
        }

        public BasicLandSearchQueue withRemainingPicks(List<BasicLandsPick> remaining) {
            return new BasicLandSearchQueue(remaining, sacrifices, shuffleAfterQueue, searchedPlayerIds,
                    destinationToHand, optionalSearch, enterAfterAllSearches, selectedLands, filter,
                    leavesLibrariesUnshuffled);
        }

        public BasicLandSearchQueue withSearchedPlayer(UUID playerId) {
            if (searchedPlayerIds.contains(playerId)) {
                return this;
            }
            List<UUID> updated = new java.util.ArrayList<>(searchedPlayerIds);
            updated.add(playerId);
            return new BasicLandSearchQueue(remainingPicks, sacrifices, shuffleAfterQueue, updated,
                    destinationToHand, optionalSearch, enterAfterAllSearches, selectedLands, filter,
                    leavesLibrariesUnshuffled);
        }

        /** The queue shuffling no library: a later step of the resolution shuffles the searchers' libraries. */
        public BasicLandSearchQueue leavingLibrariesUnshuffled() {
            return new BasicLandSearchQueue(remainingPicks, sacrifices, shuffleAfterQueue, searchedPlayerIds,
                    destinationToHand, optionalSearch, enterAfterAllSearches, selectedLands, filter, true);
        }

        public BasicLandSearchQueue toHand() {
            return new BasicLandSearchQueue(remainingPicks, sacrifices, shuffleAfterQueue,
                    searchedPlayerIds, true, optionalSearch, enterAfterAllSearches, selectedLands, filter,
                    leavesLibrariesUnshuffled);
        }
    }

    public static final LibrarySearchFollowUp NONE = new LibrarySearchFollowUp(null, null, List.of(), null, null, null);

    public LibrarySearchFollowUp {
        remainingTargetPlayerTopSearches = List.copyOf(remainingTargetPlayerTopSearches);
    }

    public static LibrarySearchFollowUp forSelectedCard(CardPredicate predicate, CardEffect effect) {
        return NONE.withSelectedCardFollowUp(new SelectedCardFollowUp(predicate, effect));
    }

    /** Runs a selected-card follow-up before putting the unchosen bounded-pick cards back randomly. */
    public static LibrarySearchFollowUp forSelectedCardWithRandomRest(
            CardPredicate predicate, CardEffect effect) {
        return forSelectedCard(predicate, effect).withSecondBoundedPick(SecondBoundedPick.terminal(true));
    }

    public static LibrarySearchFollowUp forSecondBoundedPick(CardType type, boolean restToGraveyard,
                                                              LibrarySearchDestination destination) {
        return forSecondBoundedPick(type, restToGraveyard, false, destination);
    }

    public static LibrarySearchFollowUp forSecondBoundedPick(CardPredicate predicate, String prompt,
                                                              boolean randomRest,
                                                              LibrarySearchDestination destination) {
        return forBoundedPick(SecondBoundedPick.predicate(
                predicate, prompt, randomRest, destination));
    }

    public static LibrarySearchFollowUp forSecondBoundedPick(CardType type, boolean restToGraveyard,
                                                              boolean randomRest,
                                                              LibrarySearchDestination destination) {
        return forBoundedPick(
                new SecondBoundedPick(type, restToGraveyard, null, List.of(), randomRest, destination));
    }

    /** Begins a bounded subtype-pick flow, optionally randomizing the cards left on the bottom. */
    public static LibrarySearchFollowUp forSubtypeBoundedPick(List<CardSubtype> subtypes,
                                                               boolean randomRest) {
        return forSubtypeBoundedPick(subtypes, randomRest, LibrarySearchDestination.HAND);
    }

    /** Begins a bounded subtype-pick flow with the chosen-card destination preserved. */
    public static LibrarySearchFollowUp forSubtypeBoundedPick(List<CardSubtype> subtypes,
                                                               boolean randomRest,
                                                               LibrarySearchDestination destination) {
        if (subtypes.isEmpty()) {
            return forBoundedPick(SecondBoundedPick.terminal(randomRest, destination));
        }
        return forBoundedPick(SecondBoundedPick.subtype(
                subtypes.getFirst(), subtypes.subList(1, subtypes.size()), randomRest, destination));
    }

    public static LibrarySearchFollowUp forBoundedPick(SecondBoundedPick pick) {
        return NONE.withSecondBoundedPick(pick);
    }

    /** The remaining targeted players in a multi-player search-to-top effect. */
    public static LibrarySearchFollowUp targetPlayersLibraryToTop(List<UUID> remainingSearchers) {
        return NONE.withRemainingTargetPlayerTopSearches(remainingSearchers);
    }

    public static LibrarySearchFollowUp opponentExile(PendingOpponentExileChoice choice) {
        return NONE.withOpponentExileChoice(choice);
    }

    public static LibrarySearchFollowUp imprint(UUID sourcePermanentId) {
        return NONE.withImprintSourcePermanentId(sourcePermanentId);
    }

    /**
     * The remaining APNAP per-player picks plus any forced sacrifices that follow them; with {@code shuffleAfterQueue}
     * those who searched shuffle once after all queued searches resolve.
     */
    public static LibrarySearchFollowUp basicLandSearches(List<BasicLandsPick> remainingPicks,
                                                        List<PendingForcedSacrifice> sacrifices,
                                                        boolean shuffleAfterQueue) {
        return NONE.withBasicLandSearchQueue(new BasicLandSearchQueue(remainingPicks, sacrifices, shuffleAfterQueue));
    }
}
