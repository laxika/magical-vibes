package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.service.effect.normalfx.LibrarySearchSupport;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.service.trigger.pipeline.AttachmentTriggers;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.LibraryNinjutsuEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LibraryRevealSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LibraryChoiceHandlerService {

    private final com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final com.github.laxika.magicalvibes.service.aura.AuraAttachmentService auraAttachmentService;

    private final GameQueryService gameQueryService;

    private final PredicateEvaluationService predicateEvaluationService;

    private final GraveyardService graveyardService;

    private final BattlefieldEntryService battlefieldEntryService;

    private final GameLogService gameLogService;

    private final InputCompletionService inputCompletionService;

    private final PlayerInputService playerInputService;

    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;

    private final AttachmentTriggers attachmentTriggers;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.LibrarySearchSupport librarySearchSupport;

    private final LibrarySelectionService librarySelectionService;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.ManifestService manifestService;

    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.BattlefieldPlacementService battlefieldPlacementService;

    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.ResolvedPermanentSpellEntrySupport resolvedPermanentSpellEntrySupport;

    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.spell.CastSessionService castSessionService;

    @Autowired @Lazy
    private AbilityActivationPipeline abilityActivationPipeline;

    public void handleLibraryCardChosen(GameData gameData, Player player, int cardIndex) {
        handleLibraryCardChosen(gameData, player, cardIndex, true);
    }

    /**
     * Answers the search with the card at {@code cardIndex}, taken as a plain search result unless
     * {@code offersActions} and casting it or activating its library ninjutsu is on offer.
     */
    private void handleLibraryCardChosen(GameData gameData, Player player, int cardIndex, boolean offersActions) {
        if (gameData.interaction.activeInteraction(PendingInteraction.LibrarySearch.class) == null) {
            throw new IllegalStateException("Not awaiting library search");
        }
        PendingInteraction.LibrarySearch activeSearch =
                gameData.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        LibrarySearchParams librarySearch = activeSearch != null ? activeSearch.params() : null;
        if (librarySearch == null || !player.getId().equals(activeSearch.decidingPlayerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }

        UUID playerId = librarySearch.playerId();
        List<Card> searchCards = librarySearch.cards();

        boolean canFailToFind = librarySearch.canFailToFind();
        UUID targetPlayerId = librarySearch.targetPlayerId();
        List<Card> sourceCards = librarySearch.sourceCards();
        UUID deckOwnerId = librarySearch.libraryOwnerId();

        // Validate before touching interaction state: a rejected answer must leave the prompt
        // standing so the player can answer again. Clearing first and then throwing (every branch
        // below repeats these same two checks) destroys the only thing that would resume the entry
        // parked in pendingEffectResolutionEntry, wedging the game on a stale client answer.
        if (cardIndex == -1) {
            if (!canFailToFind) {
                throw new IllegalStateException("Cannot fail to find with an unrestricted search");
            }
        } else if (cardIndex < 0 || cardIndex >= searchCards.size()) {
            throw new IllegalStateException("Invalid card index: " + cardIndex);
        }

        if (offersActions && cardIndex >= 0
                && librarySearch.allowCastFromLibraryWhileSearching()
                && (targetPlayerId == null || targetPlayerId.equals(playerId))
                && sourceCards == null
                && librarySearch.decisionPlayerId() == null
                && (librarySearch.castOnlyCardIds().contains(searchCards.get(cardIndex).getId())
                // Library ninjutsu is an activated ability, not a cast: it is on offer for a card the search
                // would find anyway, which is the point of activating it while searching.
                || librarySearchSupport.libraryNinjutsuEffect(searchCards.get(cardIndex)) != null)
                && librarySearchSupport.isLibrarySearchCastableCard(searchCards.get(cardIndex))) {
            Card selectedCard = searchCards.get(cardIndex);
            LibraryNinjutsuEffect libraryNinjutsu = librarySearchSupport.libraryNinjutsuEffect(selectedCard);
            if (libraryNinjutsu == null) {
                handleLibrarySearchCast(gameData, player, activeSearch, selectedCard);
                return;
            }
            // Library ninjutsu can only be activated with an unblocked attacker to shuffle and when nothing
            // prohibits activating it (Pithing Needle, CR 602.5); otherwise the found card is simply taken as a
            // plain search result.
            if (!unblockedAttackerIds(gameData, playerId).isEmpty()
                    && !abilityActivationPipeline.isProhibited(gameData, playerId,
                            new ActivationSource.InLibrary(playerId, selectedCard.getId()), 0)) {
                handleLibraryNinjutsu(gameData, player, activeSearch, selectedCard, libraryNinjutsu);
                return;
            }
        }

        gameData.interaction.clearAwaitingInput();
        if (librarySearch.onlyChooses()) {
            gameData.answerCardPicks(cardIndex == -1 ? List.of() : List.of(searchCards.get(cardIndex).getId()));
            inputCompletionService.finish(gameData);
            return;
        }
        if (librarySearch.onlySelects()) {
            librarySelectionService.answer(gameData, player, activeSearch, cardIndex);
            return;
        }

        finishMovingSearch(gameData, player, activeSearch, cardIndex);
    }

    /**
     * The answer to a search that moves the card it finds itself: a card of the library or the graveyard put onto the
     * battlefield attached to a permanent ({@link LibrarySearchDestination#BATTLEFIELD_ATTACHED_TO_PERMANENT}). The
     * library is then shuffled.
     */
    private void finishMovingSearch(GameData gameData, Player player, PendingInteraction.LibrarySearch search,
                                    int cardIndex) {
        LibrarySearchParams params = search.params();
        UUID playerId = params.playerId();
        UUID ownerId = params.libraryOwnerId();
        if (cardIndex == -1) {
            endMovingSearch(gameData, params, GameLog.text(
                    player.getUsername() + " chooses not to take a card. Library is shuffled."));
            return;
        }

        Card chosenCard = params.cards().get(cardIndex);
        Zone zone = Objects.requireNonNull(LibrarySearchSupport.zoneOf(gameData, chosenCard, ownerId),
                "Chosen card not found in library");
        List<Card> sourceZone = LibrarySearchSupport.cardsIn(gameData, zone, ownerId);
        if (params.decisionPlayerId() != null && !params.decisionPlayerId().equals(playerId)) {
            handleOppositionAgentChoice(gameData, player, search, chosenCard, sourceZone, ownerId);
            return;
        }
        if (gameData.pendingEffectResolutionEntry != null) {
            gameData.pendingEffectResolutionEntry.addToStep(StepKind.SEARCH,
                    StepOutcome.ofObjects(List.of(chosenCard.getId()), List.of(playerId)));
        }
        if (params.destination() != LibrarySearchDestination.BATTLEFIELD_ATTACHED_TO_PERMANENT) {
            throw new IllegalStateException("No search moves the card it finds to " + params.destination());
        }
        Permanent host = gameQueryService.findPermanentById(gameData, params.attachToPermanentId());
        if (chosenCard.isAura()
                && (host == null || !auraAttachmentService.canEnchant(gameData, chosenCard, playerId, host))) {
            // An Aura put onto the battlefield attached to what it can't enchant stays in its zone (CR 303.4i).
            endMovingSearch(gameData, params, GameLog.textCardText(player.getUsername() + " finds ", chosenCard,
                    ", but it can't enchant that permanent, so it remains where it is."));
            return;
        }
        sourceZone.remove(chosenCard);
        if (zone == Zone.GRAVEYARD) {
            graveyardService.notifyCardsLeftGraveyard(gameData, ownerId, chosenCard);
        }
        Permanent entering = new Permanent(chosenCard, zone);
        entering.setAttachedTo(params.attachToPermanentId());
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, playerId, entering);
        entering.setAttachedTo(params.attachToPermanentId());
        attachmentTriggers.equipmentBecameAttached(gameData, entering, params.attachToPermanentId());
        battlefieldEntryService.handleCreatureEnteredBattlefield(
                gameData, playerId, entering.getCard(), null, false);
        endMovingSearch(gameData, params, GameLog.text(
                player.getUsername() + " puts a card onto the battlefield. Library is shuffled."));
    }

    /** Shuffles the searched library, logs {@code result} and goes on with the resolution. */
    private void endMovingSearch(GameData gameData, LibrarySearchParams params, GameLogEntry result) {
        UUID ownerId = params.libraryOwnerId();
        if (params.shuffleAfterSelection()) {
            LibraryShuffleHelper.shuffleLibrary(gameData, ownerId);
        }
        gameLogService.append(gameData, result);
        if (params.shuffleAfterSelection() && !ownerId.equals(params.playerId())) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(ownerId) + "'s library is shuffled."));
        }
        finishSearchAndResume(gameData);
    }

    private void handleOppositionAgentChoice(GameData gameData, Player player,
                                             PendingInteraction.LibrarySearch activeSearch,
                                             Card chosenCard, List<Card> sourceZone, UUID deckOwnerId) {
        LibrarySearchParams librarySearch = activeSearch.params();
        librarySelectionService.exileUnderOppositionAgent(
                gameData, player, activeSearch, chosenCard, sourceZone, deckOwnerId);

        if (librarySearch.shuffleAfterSelection()) {
            LibraryShuffleHelper.shuffleLibrary(gameData, deckOwnerId);
        }
        gameLogService.append(gameData, GameLog.text(
                player.getUsername() + "'s library is shuffled after Opposition Agent's replacement."));
        finishSearchAndResume(gameData);
    }

    /**
     * Casts {@code card} from the searched library through the cast session ({@code CastSource.Library}), paying its
     * mana cost or an alternative cost its caster names (CR 601.2b, 118.9a), with a chance to activate mana abilities
     * before paying (CR 601.2g); the search goes on afterwards, whether the cast is made or not
     * ({@link #continueSearchAfterCast}).
     */
    private void handleLibrarySearchCast(GameData gameData, Player player,
                                         PendingInteraction.LibrarySearch activeSearch, Card card) {
        gameData.interaction.clearAwaitingInput();
        castSessionService.castFromLibrary(gameData, player, activeSearch.params().playerId(), card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.whileSearching(activeSearch)), false);
    }

    /**
     * Picks up {@code search} where it was left once the cast of {@code cardId} made while it went on is made
     * ({@code made}: the search goes on without that card) or isn't (it goes on as it was, the card back in its
     * place).
     */
    public void continueSearchAfterCast(GameData gameData, UUID playerId, PendingInteraction.LibrarySearch search,
                                        UUID cardId, boolean made) {
        if (made) {
            continueLibrarySearchAfterLibraryAction(gameData, playerId, search, cardId);
        } else {
            librarySelectionService.begin(gameData, search);
        }
    }

    private void handleLibraryNinjutsu(GameData gameData, Player player,
                                       PendingInteraction.LibrarySearch activeSearch, Card card,
                                       LibraryNinjutsuEffect libraryNinjutsu) {
        UUID playerId = player.getId();
        List<UUID> attackers = unblockedAttackerIds(gameData, playerId);
        if (attackers.isEmpty()) {
            throw new IllegalStateException("Library ninjutsu requires an unblocked attacker you control");
        }

        playerInputService.beginRuleAnyTargetChoice(
                gameData,
                playerId,
                attackers,
                List.of(playerId),
                new PermanentChoiceContext.LibraryNinjutsu(activeSearch, card, libraryNinjutsu.manaCost()),
                "Choose an unblocked attacker to shuffle into your library for library ninjutsu, or choose yourself "
                        + "to find the card without activating it.");
    }

    private List<UUID> unblockedAttackerIds(GameData gameData, UUID playerId) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, new PermanentIsUnblockedAttackingPredicate()))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .map(Permanent::getId)
                .toList();
    }

    /**
     * Completes the attacker choice made after a library-ninjutsu card was selected. The player's own id finds the
     * card without activating it. A refused activation (its mana can't be paid) returns to the moment before it began
     * (CR 602.2), the search's choice of a card.
     */
    public void completeLibraryNinjutsuChoice(GameData gameData, Player player, UUID attackerId,
                                              PermanentChoiceContext.LibraryNinjutsu choice) {
        if (player.getId().equals(attackerId)) {
            librarySelectionService.begin(gameData, choice.search());
            handleLibraryCardChosen(gameData, player, indexOf(choice.search().params().cards(), choice.card()), false);
            return;
        }
        Card shuffledAttacker = gameData.playerBattlefields.getOrDefault(player.getId(), List.of()).stream()
                .filter(permanent -> permanent.getId().equals(attackerId))
                .map(Permanent::getOriginalCard)
                .findFirst()
                .orElse(null);
        try {
            abilityActivationPipeline.activate(gameData, player,
                    ActivationRequest.from(new ActivationSource.InLibrary(player.getId(), choice.card().getId()))
                            .pay(CostPayment.permanent(CostKey.ability(0), attackerId))
                            .build());
        } catch (IllegalStateException exception) {
            librarySelectionService.begin(gameData, choice.search());
            throw exception;
        }

        continueLibrarySearchAfterLibraryAction(gameData, player.getId(),
                withShuffledAttacker(gameData, player, choice.search(), shuffledAttacker), choice.card().getId());
    }

    private static int indexOf(List<Card> cards, Card wanted) {
        return cards.stream().map(Card::getId).toList().indexOf(wanted.getId());
    }

    /**
     * The attacker shuffled into the library as library ninjutsu's cost is a card in the library the search is
     * still looking through, so a search it matches can find it.
     */
    private PendingInteraction.LibrarySearch withShuffledAttacker(GameData gameData, Player player,
                                                                   PendingInteraction.LibrarySearch search,
                                                                   Card shuffledAttacker) {
        LibrarySearchParams params = search.params();
        UUID deckOwnerId = params.targetPlayerId() != null ? params.targetPlayerId() : player.getId();
        if (shuffledAttacker == null || params.sourceCards() != null
                || params.cards().stream().anyMatch(card -> card.getId().equals(shuffledAttacker.getId()))) {
            return search;
        }
        Card inLibrary = gameData.playerDecks.getOrDefault(deckOwnerId, List.of()).stream()
                .filter(card -> card.getId().equals(shuffledAttacker.getId()))
                .findFirst()
                .orElse(null);
        if (inLibrary == null || librarySearchSupport.stillFindable(gameData, params.limits(), List.of(inLibrary),
                params.found(), deckOwnerId).isEmpty()) {
            return search;
        }
        List<Card> cards = new ArrayList<>(params.cards());
        cards.add(inLibrary);
        return new PendingInteraction.LibrarySearch(params.withCards(cards),
                search.messagePrompt(), search.messageCanFailToFind());
    }

    private void continueLibrarySearchAfterLibraryAction(GameData gameData, UUID playerId,
                                                         PendingInteraction.LibrarySearch activeSearch, UUID cardId) {
        LibrarySearchParams librarySearch = activeSearch.params();

        List<Card> remainingCards = librarySearch.cards().stream()
                .filter(searchCard -> !searchCard.getId().equals(cardId))
                .toList();
        if (remainingCards.isEmpty() && librarySearch.onlySelects()) {
            librarySelectionService.goOn(gameData, librarySearch);
            return;
        }
        if (remainingCards.isEmpty()) {
            UUID deckOwnerId = librarySearch.targetPlayerId() != null
                    ? librarySearch.targetPlayerId() : playerId;
            if (librarySearch.shuffleAfterSelection()) {
                LibraryShuffleHelper.shuffleLibrary(gameData, deckOwnerId);
            }
            finishSearchAndResume(gameData);
            return;
        }

        librarySelectionService.begin(gameData, new PendingInteraction.LibrarySearch(
                librarySearch.withCards(new ArrayList<>(remainingCards)),
                activeSearch.messagePrompt(), activeSearch.messageCanFailToFind()));
    }

    private void resolveManifestChoice(GameData gameData, UUID controllerId,
                                       List<Card> selectedCards, List<Card> remainingCards,
                                       boolean remainingToGraveyard) {
        if (selectedCards.size() != 1 || remainingCards.size() > 1) {
            throw new IllegalStateException("Manifest selection must choose exactly one of at most two cards");
        }

        StackEntry sourceEntry = gameData.pendingEffectResolutionEntry;
        Card sourceCard = sourceEntry == null ? selectedCards.getFirst() : sourceEntry.getCard();
        Permanent manifestedPermanent = manifestService.manifestCardAndReturnPermanent(
                gameData, controllerId, sourceCard, selectedCards.getFirst());
        if (sourceEntry != null && manifestedPermanent != null) {
            sourceEntry.setChosenPermanentId(manifestedPermanent.getId());
            // The manifest dread step ends with this answer: "that creature" is thisWay(MANIFEST) (CR 701.62a).
            sourceEntry.recordStep(StepKind.MANIFEST,
                    StepOutcome.ofObjects(List.of(manifestedPermanent.getId()), List.of(controllerId)));
        }

        // A card that can't be manifested is put into the graveyard with the other card, or stays in the library.
        if (manifestedPermanent == null && remainingToGraveyard) {
            List<Card> unmanifested = new ArrayList<>(selectedCards);
            unmanifested.addAll(remainingCards);
            graveyardService.addCardsFromLibraryToGraveyard(gameData, controllerId, unmanifested);
            // Only the card not chosen is one "put into your graveyard this way".
            Card other = remainingCards.isEmpty() ? null : remainingCards.getFirst();
            ActionEvents.manifestedDread(gameData, controllerId, other != null
                    && gameData.playerGraveyards.get(controllerId).stream()
                    .anyMatch(card -> card.getId().equals(other.getId())) ? other : null);
            finishSearchAndResume(gameData);
            return;
        }
        if (manifestedPermanent == null) {
            gameData.playerDecks.get(controllerId).addFirst(selectedCards.getFirst());
        }
        if (remainingCards.isEmpty()) {
            if (remainingToGraveyard) {
                ActionEvents.manifestedDread(gameData, controllerId, null);
            }
            finishSearchAndResume(gameData);
            return;
        }

        Card remainingCard = remainingCards.getFirst();
        if (remainingToGraveyard) {
            boolean enteredGraveyard = graveyardService.addCardToGraveyard(
                    gameData, controllerId, remainingCard, Zone.LIBRARY);
            ActionEvents.manifestedDread(gameData, controllerId,
                    enteredGraveyard ? remainingCard : null);
            finishSearchAndResume(gameData);
            return;
        }

        gameData.playerDecks.get(controllerId).addFirst(remainingCard);
        // The other card was only looked at, so its name stays out of the public log (the choice's
        // card name is what the destination log line prints).
        interactionHandlerRegistry.begin(gameData, new ChoiceContext.LibraryEndChoice(
                controllerId, List.of(remainingCard.getId()), "a card", ChoiceContext.LibraryEndChoice.TOP)
                .askedOf(controllerId));
    }

    /** Ends a search: the resolution it was part of goes on. */
    private void finishSearchAndResume(GameData gameData) {
        inputCompletionService.finish(gameData);
    }

    public void completeTappedEntryStateChoice(GameData gameData,
            com.github.laxika.magicalvibes.model.BattlefieldEntryRequest request) {
        if (battlefieldEntryBatchSupport.completeNativeChoice(gameData, request)) {
            inputCompletionService.finish(gameData);
            return;
        }
        battlefieldPlacementService.place(gameData, request);
        finishResumedEntry(gameData, request);
    }

    /**
     * Applies the controller's choice of counter replacement order for an entering permanent and,
     * once its entry completes, handles it as having entered the battlefield (CR 616.1).
     */
    public void completeEntryCounterReplacementOrder(GameData gameData,
            com.github.laxika.magicalvibes.model.ChoiceContext.EntryCounterReplacementOrder order, String label) {
        if (battlefieldPlacementService.resolveEntryCounterReplacementOrder(gameData, order, label)) {
            finishResumedEntry(gameData, order.request());
        } else {
            inputCompletionService.publishStateAfterInput(gameData);
        }
    }

    private void finishResumedEntry(GameData gameData,
            com.github.laxika.magicalvibes.model.BattlefieldEntryRequest request) {
        resolvedPermanentSpellEntrySupport.finishResumedEntry(gameData, request);
        inputCompletionService.finish(gameData);
    }

    public void handleLibraryRevealChoice(GameData gameData, Player player, List<UUID> cardIds) {
        PendingInteraction.LibraryRevealChoice libraryRevealChoice =
                gameData.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        if (libraryRevealChoice == null || !player.getId().equals(libraryRevealChoice.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }

        List<UUID> validIds = libraryRevealChoice.validCardIds();
        if (cardIds == null) {
            cardIds = List.of();
        }

        for (UUID cardId : cardIds) {
            if (!validIds.contains(cardId)) {
                throw new IllegalStateException("Invalid card: " + cardId);
            }
        }

        Set<UUID> uniqueIds = new HashSet<>(cardIds);
        if (uniqueIds.size() != cardIds.size()) {
            throw new IllegalStateException("Duplicate card IDs in selection");
        }
        if (libraryRevealChoice.totalManaValueBound() != null) {
            int selectedManaValue = allCardsMatchingIds(libraryRevealChoice.allCards(), cardIds).stream()
                    .mapToInt(gameData::manaValueOf)
                    .sum();
            if (selectedManaValue > libraryRevealChoice.totalManaValueBound()) {
                throw new IllegalStateException("Selected cards exceed the total mana value limit of "
                        + libraryRevealChoice.totalManaValueBound());
            }
        }

        if (libraryRevealChoice.requireDistinctPowers()) {
            Set<Integer> selectedPowers = new HashSet<>();
            for (Card card : libraryRevealChoice.allCards()) {
                if (cardIds.contains(card.getId())) {
                    Integer currentPower = gameQueryService.getEffectiveCardPower(gameData, card);
                    int power = currentPower == null ? 0 : currentPower;
                    if (!selectedPowers.add(power)) {
                        throw new IllegalStateException("Selected cards must have different powers");
                    }
                }
            }
        }
        // Last: the most that may be chosen follows from the bounds above, whose message says more.
        if (cardIds.size() < libraryRevealChoice.minCount()
                || cardIds.size() > libraryRevealChoice.maxCount()) {
            throw new IllegalStateException("Invalid number of cards selected");
        }

        // Only now: a rejected answer leaves the prompt standing, so the player can answer again.
        gameData.interaction.clearAwaitingInput();
        completeLibraryRevealChoice(gameData, libraryRevealChoice, cardIds);
    }

    /**
     * Completes a validated library reveal choice ({@link #handleLibraryRevealChoice}): hands the answer to the step that
     * waits for it, or puts the picked cards onto the battlefield face down.
     */
    private void completeLibraryRevealChoice(GameData gameData,
                                             PendingInteraction.LibraryRevealChoice libraryRevealChoice,
                                             List<UUID> cardIds) {
        PendingInteraction.LibraryRevealChoice.OntoBattlefield onto = libraryRevealChoice.onto();
        if (onto == null) {
            gameData.answerCardPicks(cardIds);
            inputCompletionService.finish(gameData);
            return;
        }
        UUID controllerId = libraryRevealChoice.playerId();
        List<Card> selectedCards = allCardsMatchingIds(libraryRevealChoice.allCards(), cardIds);
        List<Card> remainingCards = new ArrayList<>(libraryRevealChoice.allCards());
        remainingCards.removeAll(selectedCards);
        if (onto.manifested()) {
            resolveManifestChoice(gameData, controllerId, selectedCards, remainingCards,
                    onto.rest() == LookDestination.GRAVEYARD);
            return;
        }
        cloak(gameData, controllerId, selectedCards);
        Collections.shuffle(remainingCards);
        gameData.playerDecks.get(controllerId).addAll(remainingCards);
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(controllerId) + " puts "
                + LibraryRevealSupport.pluralCards(selectedCards.size()) + " face down onto the battlefield. The rest "
                + "are put on the bottom of their library in a random order."));
        if (!gameData.interaction.isAwaitingInput()) {
            finishSearchAndResume(gameData);
        }
    }

    /** The cards, already out of the library, enter together face down as cloaked creatures (CR 701.58a). */
    private void cloak(GameData gameData, UUID controllerId, List<Card> cards) {
        Set<CardType> enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        List<Permanent> entered = new ArrayList<>();
        for (Card card : cards) {
            Permanent permanent = new Permanent(card, Zone.LIBRARY);
            permanent.setFaceDownAsCloaked();
            permanent.setPutOntoBattlefieldBy(controllerId);
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, permanent, enterTappedTypes,
                    entered);
            entered.add(permanent);
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(controllerId)
                    + " puts a card onto the battlefield face down."));
        }
        battlefieldEntryBatchSupport.processEntries(gameData, entered);
    }

    private static List<Card> allCardsMatchingIds(List<Card> cards, List<UUID> ids) {
        Set<UUID> selectedIds = new HashSet<>(ids);
        return cards.stream().filter(card -> selectedIds.contains(card.getId())).toList();
    }
}
