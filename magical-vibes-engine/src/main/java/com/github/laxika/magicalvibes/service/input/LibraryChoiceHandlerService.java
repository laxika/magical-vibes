package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.service.effect.normalfx.LibrarySearchSupport;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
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
import com.github.laxika.magicalvibes.model.PendingGuildFeud;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingLibraryRevealRemainder;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PendingMemoriesReturningChoice;
import com.github.laxika.magicalvibes.model.PendingPortalPileSearch;
import com.github.laxika.magicalvibes.model.PendingPsychoticEpisodeChoice;
import com.github.laxika.magicalvibes.model.PendingReturnExiledWithSourceCard;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.LibraryNinjutsuEffect;
import com.github.laxika.magicalvibes.model.effect.LibrarySelectionFollowUp;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardMayPutMatchingOntoBattlefieldElseToHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LibraryRevealSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileMatchingCardsFromGraveyardAndLibrarySupport;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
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

    private final LegendRuleService legendRuleService;

    private final GameLogService gameLogService;

    private final InputCompletionService inputCompletionService;

    private final PlayerInputService playerInputService;

    private final ExileService exileService;

    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;

    private final AttachmentTriggers attachmentTriggers;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.LibrarySearchSupport librarySearchSupport;

    private final LibrarySelectionService librarySelectionService;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport lifeSupport;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.MemoriesReturningEffectHandler memoriesReturningEffectHandler;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.GuildFeudSupport guildFeudSupport;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.ReturnCardExiledWithSourceToBattlefieldEffectHandler returnCardExiledWithSourceToBattlefieldEffectHandler;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.PutCardExiledWithSourceIntoHandEffectHandler putCardExiledWithSourceIntoHandEffectHandler;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.ManifestService manifestService;

    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.BattlefieldPlacementService battlefieldPlacementService;

    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.ResolvedPermanentSpellEntrySupport resolvedPermanentSpellEntrySupport;

    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.spell.CastSessionService castSessionService;

    @Autowired @Lazy
    private AbilityActivationPipeline abilityActivationPipeline;

    @Autowired @Lazy
    private PermanentChoiceHandlerService permanentChoiceHandlerService;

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
     * The answer to a search that moves the card it finds itself: matching cards exiled one after another to be cast this
     * turn ({@link LibrarySearchDestination#EXILE_PLAYABLE_ANY_NUMBER}), or a card of the library or the graveyard put
     * onto the battlefield attached to a permanent
     * ({@link LibrarySearchDestination#BATTLEFIELD_ATTACHED_TO_PERMANENT}). The library is then shuffled.
     */
    private void finishMovingSearch(GameData gameData, Player player, PendingInteraction.LibrarySearch search,
                                    int cardIndex) {
        LibrarySearchParams params = search.params();
        UUID playerId = params.playerId();
        UUID ownerId = params.libraryOwnerId();
        List<Card> deck = gameData.playerDecks.get(ownerId);
        boolean exiling = params.destination() == LibrarySearchDestination.EXILE_PLAYABLE_ANY_NUMBER;
        if (cardIndex == -1) {
            gameData.closeExileBatch();
            endMovingSearch(gameData, params, GameLog.text(player.getUsername() + (exiling
                    ? " stops searching. Library is shuffled." : " chooses not to take a card. Library is shuffled.")));
            return;
        }

        Card chosenCard = params.cards().get(cardIndex);
        Zone zone = Objects.requireNonNull(LibrarySearchSupport.zoneOf(gameData, chosenCard, ownerId),
                "Chosen card not found in library");
        List<Card> sourceZone = LibrarySearchSupport.cardsIn(gameData, zone, ownerId);
        if (params.decisionPlayerId() != null && !params.decisionPlayerId().equals(playerId)) {
            handleOppositionAgentChoice(gameData, player, search, chosenCard, sourceZone, deck, ownerId);
            return;
        }
        if (gameData.pendingEffectResolutionEntry != null) {
            gameData.pendingEffectResolutionEntry.addToStep(StepKind.SEARCH,
                    StepOutcome.ofObjects(List.of(chosenCard.getId()), List.of(playerId)));
        }
        if (exiling) {
            sourceZone.remove(chosenCard);
            gameData.openExileBatch();
            exileService.exileCard(gameData, ownerId, chosenCard);
            ExileMatchingCardsFromGraveyardAndLibrarySupport.grantCastPermission(gameData, playerId, chosenCard);
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " exiles ", chosenCard, "."));
            // A later pick is of the same search, so it keeps to the cards the search could find as it began.
            List<Card> remainingMatches = params.cards().stream().filter(deck::contains).toList();
            if (!remainingMatches.isEmpty()) {
                librarySelectionService.begin(gameData, new PendingInteraction.LibrarySearch(
                        params.toBuilder().cards(new ArrayList<>(remainingMatches))
                                .remainingCount(remainingMatches.size()).build(),
                        search.messagePrompt(), true));
                return;
            }
            endMovingSearch(gameData, params, null);
            return;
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
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, playerId, entering,
                battlefieldEntryService.snapshotEnterTappedTypes(gameData), List.of(), null);
        entering.setAttachedTo(params.attachToPermanentId());
        attachmentTriggers.equipmentBecameAttached(gameData, entering, params.attachToPermanentId());
        battlefieldEntryService.handleCreatureEnteredBattlefield(
                gameData, playerId, entering.getCard(), null, false);
        endMovingSearch(gameData, params, GameLog.text(
                player.getUsername() + " puts a card onto the battlefield. Library is shuffled."));
    }

    /** Shuffles the searched library, logs {@code result} unless it is {@code null} and goes on with the resolution. */
    private void endMovingSearch(GameData gameData, LibrarySearchParams params, GameLogEntry result) {
        UUID ownerId = params.libraryOwnerId();
        if (params.shuffleAfterSelection()) {
            LibraryShuffleHelper.shuffleLibrary(gameData, ownerId);
        }
        if (result != null) {
            gameLogService.append(gameData, result);
        }
        if (params.shuffleAfterSelection() && !ownerId.equals(params.playerId())) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(ownerId) + "'s library is shuffled."));
        }
        finishSearchAndResume(gameData);
    }

    private void handleOppositionAgentChoice(GameData gameData, Player player,
                                             PendingInteraction.LibrarySearch activeSearch,
                                             Card chosenCard, List<Card> sourceZone, List<Card> deck,
                                             UUID deckOwnerId) {
        LibrarySearchParams librarySearch = activeSearch.params();
        librarySelectionService.exileUnderOppositionAgent(
                gameData, player, activeSearch, chosenCard, sourceZone, deckOwnerId);

        if (librarySearch.remainingCount() > 1) {
            List<Card> found = new ArrayList<>(librarySearch.found());
            found.add(chosenCard);
            List<Card> remainingMatches = librarySearchSupport.stillFindable(gameData, librarySearch.limits(),
                    librarySearch.cards().stream().filter(deck::contains).toList(), found, deckOwnerId);
            if (!remainingMatches.isEmpty()) {
                librarySelectionService.begin(gameData, new PendingInteraction.LibrarySearch(
                        librarySearch.toBuilder().cards(remainingMatches).found(found)
                                .remainingCount(librarySearch.remainingCount() - 1).build(),
                        activeSearch.messagePrompt(), activeSearch.messageCanFailToFind()));
                return;
            }
        }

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

    /** Ends a search: its batch of exiled cards is closed, then the resolution it was part of goes on. */
    private void finishSearchAndResume(GameData gameData) {
        gameData.closeExileBatch();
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

    /**
     * Places multiple cards onto the battlefield simultaneously per CR 608.2f.
     * All permanents are added first, then ETB triggers are processed after all are on the battlefield.
     */
    private List<Permanent> placeCardsOnBattlefieldSimultaneously(GameData gameData, List<Card> cards, UUID ownerId,
                                                                  boolean tapped,
                                                                  EnterWithCountersEffect enterWithCounters,
                                                                  boolean cloaked) {
        List<Permanent> permanents = new ArrayList<>();
        List<Card> placedCards = new ArrayList<>();
        String ownerName = gameData.playerIdToName.get(ownerId);

        // Snapshot enter-tapped types ONCE before any permanent enters (CR 608.2f)
        Set<CardType> enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);

        // Grafdigger's Cage etc.: matching cards (e.g. creature cards) in libraries can't enter the
        // battlefield. Any blocked card stays in the library, which is then shuffled.
        boolean anyBlocked = false;

        // Phase 1: Place all permanents on the battlefield simultaneously. Carrying the batch keeps
        // them from applying their own replacement/static abilities to each other (CR 614.12), the
        // same way the enter-tapped snapshot above is frozen before any of them enters.
        List<Permanent> batch = new ArrayList<>();
        for (Card card : cards) {
            // Xenagos, the Reveler exiles the looked-at cards first: those enter from exile.
            boolean fromExile = gameData.findExiledCard(card.getId()) != null;
            if (!fromExile && gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, Zone.LIBRARY)) {
                gameData.playerDecks.computeIfAbsent(ownerId, k -> new ArrayList<>()).add(card);
                anyBlocked = true;
                gameLogService.append(gameData, GameLog.cardThen(card,
                        " can't enter the battlefield from a library; it stays in the library."));
                continue;
            }
            if (fromExile) {
                gameData.removeFromExile(card.getId());
            }
            Permanent perm = new Permanent(card, fromExile ? Zone.EXILE : Zone.LIBRARY);
            if (fromExile) {
                perm.setEnteredFromExile(true);
            }
            if (cloaked) {
                perm.setFaceDownAsCloaked();
            }
            if (tapped) perm.tap();
            perm.setPutOntoBattlefieldBy(ownerId);
            battlefieldEntryService.putPermanentOntoBattlefield(
                    gameData, ownerId, perm, enterTappedTypes, batch, enterWithCounters);
            batch.add(perm);
            permanents.add(perm);
            placedCards.add(card);

            if (cloaked) {
                gameLogService.append(gameData, GameLog.text(
                        ownerName + " puts a card onto the battlefield face down."));
            } else if (tapped) {
                gameLogService.append(gameData, GameLog.entersBattlefieldTappedUnder(card, ownerName));
            } else {
                gameLogService.append(gameData, GameLog.entersBattlefieldUnder(card, ownerName));
            }
        }

        if (cards.size() == 1 && permanents.size() == 1 && gameData.pendingEffectResolutionEntry != null) {
            gameData.pendingEffectResolutionEntry.setChosenPermanentId(permanents.getFirst().getId());
        }
        if (!permanents.isEmpty() && gameData.pendingEffectResolutionEntry != null) {
            gameData.pendingEffectResolutionEntry.setSearchedPermanentIds(
                    permanents.stream().map(Permanent::getId).toList());
        }

        if (anyBlocked) {
            java.util.Collections.shuffle(gameData.playerDecks.get(ownerId));
        }

        // Phase 2: Process ETB triggers after all permanents are on the battlefield (CR 608.2f)
        battlefieldEntryBatchSupport.processEntries(gameData, permanents);
        for (int i = 0; !cloaked && i < placedCards.size(); i++) {
            Card card = placedCards.get(i);
            if (card.hasType(CardType.PLANESWALKER) && card.getLoyalty() != null) {
                permanents.get(i).setSummoningSick(false);
            }
        }

        if (!gameData.interaction.isAwaitingInput()) {
            legendRuleService.checkLegendRule(gameData, ownerId);
        }
        return permanents;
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
        if (cardIds.size() < libraryRevealChoice.minCount()
                || cardIds.size() > libraryRevealChoice.maxCount()) {
            throw new IllegalStateException("Invalid number of cards selected");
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

        UUID controllerId = libraryRevealChoice.playerId();
        List<Card> allRevealedCards = libraryRevealChoice.allCards();
        if (libraryRevealChoice.requireDistinctPowers()) {
            Set<Integer> selectedPowers = new HashSet<>();
            for (Card card : allRevealedCards) {
                if (cardIds.contains(card.getId())) {
                    Integer currentPower = gameQueryService.getEffectiveCardPower(gameData, card);
                    int power = currentPower == null ? 0 : currentPower;
                    if (!selectedPowers.add(power)) {
                        throw new IllegalStateException("Selected cards must have different powers");
                    }
                }
            }
        }

        // Validate before touching interaction state, joining the three checks above: a rejected
        // answer must leave the prompt standing so the player can answer again. Clearing first and
        // then throwing destroys the only thing that would resume the entry parked in
        // pendingEffectResolutionEntry, wedging the game on a stale client answer. The life-payment
        // branches below read nothing the clear touches, so hoisting their affordability checks is
        // a pure move; the inner checks stay as defence.
        if (libraryRevealChoice.lifeCostPerSelection() > 0 && libraryRevealChoice.beneficiaryPlayerId() != null) {
            requirePunisherLifeAffordable(gameData, cardIds.size(),
                    libraryRevealChoice.beneficiaryPlayerId(), libraryRevealChoice.lifeCostPerSelection());
        }
        if (isControllerLifePaymentChoice(libraryRevealChoice)) {
            requireControllerLifeAffordable(gameData, cardIds.size(), controllerId,
                    libraryRevealChoice.lifeCostPerSelection());
        }

        // Clear awaiting state
        gameData.interaction.clearAwaitingInput();

        if (!asksSelectionLifeChangeFirst(gameData, player, libraryRevealChoice, cardIds)) {
            completeLibraryRevealChoice(gameData, player, libraryRevealChoice, cardIds);
        }
    }

    /**
     * Completes a validated library reveal choice ({@link #handleLibraryRevealChoice}).
     */
    private void completeLibraryRevealChoice(GameData gameData, Player player,
                                             PendingInteraction.LibraryRevealChoice libraryRevealChoice,
                                             List<UUID> cardIds) {
        UUID controllerId = libraryRevealChoice.playerId();
        List<Card> allRevealedCards = libraryRevealChoice.allCards();
        String playerName = gameData.playerIdToName.get(controllerId);

        PendingPsychoticEpisodeChoice psychoticEpisodeChoice =
                gameData.pollPendingInteraction(PendingPsychoticEpisodeChoice.class);
        if (psychoticEpisodeChoice != null) {
            handlePsychoticEpisodeChoice(gameData, player, psychoticEpisodeChoice,
                    allRevealedCards, cardIds);
            return;
        }

        if (gameData.hasPendingInteraction(PendingMemoriesReturningChoice.class)) {
            handleMemoriesReturningChoice(gameData, allRevealedCards, cardIds);
            return;
        }

        // Endless Horizons upkeep: controller chose which card exiled with the source to return.
        if (gameData.hasPendingInteraction(PendingReturnExiledWithSourceCard.class)) {
            handleReturnExiledWithSourceCard(gameData, allRevealedCards, cardIds, controllerId);
            return;
        }

        // Phyrexian Portal: controller searched the kept pile; the rest shuffles into their library.
        if (gameData.hasPendingInteraction(PendingPortalPileSearch.class)) {
            handlePortalPileSearch(gameData, allRevealedCards, cardIds, controllerId);
            return;
        }

        // Punisher reveal (Sword-Point Diplomacy etc.): opponent chose which cards to deny (paying life)
        if (libraryRevealChoice.lifeCostPerSelection() > 0 && libraryRevealChoice.beneficiaryPlayerId() != null) {
            handlePunisherRevealChoice(gameData, allRevealedCards, cardIds,
                    libraryRevealChoice.beneficiaryPlayerId(), libraryRevealChoice.lifeCostPerSelection());
            return;
        }

        // Separate selected cards from the rest
        Set<UUID> selectedIds = new HashSet<>(cardIds);
        List<Card> selectedCards = new ArrayList<>();
        List<Card> remainingCards = new ArrayList<>();
        for (Card card : allRevealedCards) {
            if (selectedIds.contains(card.getId())) {
                selectedCards.add(card);
            } else {
                remainingCards.add(card);
            }
        }

        if (libraryRevealChoice.selectLandsAfterHand()) {
            handleHandSelectionThenLandSelection(gameData, controllerId, playerName,
                    selectedCards, remainingCards);
            return;
        }

        if (libraryRevealChoice.selectedToTop()) {
            if (!selectedCards.isEmpty()) {
                GameLog.Builder revealBuilder = GameLog.builder().text(playerName + " reveals ");
                for (int i = 0; i < selectedCards.size(); i++) {
                    if (i > 0) revealBuilder.text(", ");
                    revealBuilder.card(selectedCards.get(i));
                }
                gameLogService.append(gameData, revealBuilder.text(".").build());
            }
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(
                    controllerId, allRevealedCards, true, controllerId,
                    "Put the selected cards on top of your library and the rest on the bottom in any order.",
                    cardIds));
            return;
        }

        if (libraryRevealChoice.recordSelectedCount() && gameData.pendingEffectResolutionEntry != null) {
            gameData.pendingEffectResolutionEntry.setEventValue(selectedCards.size());
        }

        if (libraryRevealChoice.selectedToManifest()) {
            resolveManifestChoice(gameData, controllerId, selectedCards, remainingCards,
                    libraryRevealChoice.remainingToGraveyard());
            return;
        }

        if (libraryRevealChoice.selectedCardMayGoToHandIfBattlefieldDeclined()) {
            resolveMayPutSelectedCardOntoBattlefieldElseToHand(
                    gameData, libraryRevealChoice, controllerId, selectedCards, remainingCards);
            return;
        }

        if (libraryRevealChoice.selectedToHand()) {
            if (libraryRevealChoice.recordsChoice()) {
                recordChosenIntoHand(gameData, controllerId, selectedCards);
            }
            boolean controllerLifePayment = libraryRevealChoice.payLifePerSelection();
            resolveRevealChoiceToHand(gameData, controllerId, playerName, selectedCards, remainingCards,
                    libraryRevealChoice.reorderRemainingToBottom(), libraryRevealChoice.remainingToGraveyard(),
                    libraryRevealChoice.remainingToExile(), libraryRevealChoice.randomRemainingToBottom(),
                    libraryRevealChoice.gainLifeEqualToSelectedCardManaValue(),
                    gameData.pendingEffectResolutionEntry,
                    controllerLifePayment ? 0 : libraryRevealChoice.lifeCostPerSelection(),
                    controllerLifePayment ? libraryRevealChoice.lifeCostPerSelection() : 0,
                    libraryRevealChoice.revealSelected());
            return;
        }

        if (libraryRevealChoice.selectedCardsToBattlefieldType() != null) {
            resolveRevealChoiceSplitByType(gameData, controllerId, playerName, selectedCards, remainingCards,
                    libraryRevealChoice.selectedCardsToBattlefieldType(),
                    libraryRevealChoice.selectedToBattlefieldTapped());
            return;
        }

        // Put selected cards onto the battlefield
        // A cloaked card is a 2/2 face-down creature card as it enters (CR 701.58a), so creature-only
        // prohibitions such as Grafdigger's Cage stop it even when the card itself is not a creature.
        // Cards exiled before the choice (Xenagos, the Reveler) enter from exile, so library-only
        // restrictions such as Grafdigger's Cage don't apply to them.
        List<Card> blockedCards = selectedCards.stream()
                .filter(card -> gameData.findExiledCard(card.getId()) == null)
                .filter(card -> libraryRevealChoice.selectedToBattlefieldCloaked()
                        ? gameQueryService.isManifestBlockedFromZone(gameData, card, Zone.LIBRARY)
                        : gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, Zone.LIBRARY))
                .toList();
        selectedCards.removeAll(blockedCards);
        remainingCards.addAll(blockedCards);
        if (!libraryRevealChoice.selectedToBattlefieldCloaked()) {
            // An Aura that could enchant nothing doesn't enter (CR 303.4g): it is one of the cards that weren't put.
            List<Card> hostlessAuras = selectedCards.stream()
                    .filter(card -> auraAttachmentService.hasNothingToEnchant(gameData, card, controllerId)).toList();
            selectedCards.removeAll(hostlessAuras);
            remainingCards.addAll(hostlessAuras);
        }
        Set<CardType> enterTappedTypesSnapshot = EnumSet.noneOf(CardType.class);
        enterTappedTypesSnapshot.addAll(battlefieldEntryService.snapshotEnterTappedTypes(gameData));
        List<UUID> selectedPermanentIds = new ArrayList<>();
        if (!libraryRevealChoice.selectedToBattlefieldCloaked()
                && libraryRevealChoice.battlefieldEntryReplacement() == null
                && libraryRevealChoice.battlefieldSelectionFollowUp() == null
                && selectedCards.stream().allMatch(card -> isTakenFromEveryZone(gameData, card))) {
            // The chosen cards enter in one event (CR 603.6a); each Aura's host is chosen as it enters
            // (CR 303.4f) among objects already on the battlefield. They go back into the library they
            // were revealed from so one that can't enter stays there.
            List<Card> library = gameData.playerDecks.get(controllerId);
            library.addAll(selectedCards);
            battlefieldEntryBatchSupport.begin(gameData, selectedCards.stream()
                    .map(card -> new com.github.laxika.magicalvibes.model.BattlefieldEntryCard(
                            controllerId, controllerId, card, Zone.LIBRARY, null)
                            .withTapped(libraryRevealChoice.selectedToBattlefieldTapped()))
                    .toList());
            if (!gameData.interaction.isAwaitingInput()) {
                List<UUID> enteredIds = gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                        .filter(permanent -> selectedIds.contains(permanent.getOriginalCard().getId()))
                        .map(Permanent::getId)
                        .toList();
                StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
                if (pendingEntry != null && selectedCards.size() == 1 && enteredIds.size() == 1) {
                    pendingEntry.setChosenPermanentId(enteredIds.getFirst());
                }
                if (pendingEntry != null && !enteredIds.isEmpty()
                        && libraryRevealChoice.selectedToBattlefieldSimultaneously()) {
                    pendingEntry.setSearchedPermanentIds(enteredIds);
                }
                selectedCards.removeIf(library::contains);
            }
        } else if (selectedCards.size() == 1 && selectedCards.getFirst().isAura()
                && !libraryRevealChoice.selectedToBattlefieldCloaked()
                && !libraryRevealChoice.selectedToBattlefieldTapped()
                && libraryRevealChoice.battlefieldEntryReplacement() == null) {
            Card aura = selectedCards.getFirst();
            List<Card> library = gameData.playerDecks.get(controllerId);
            library.add(aura);
            battlefieldEntryBatchSupport.begin(gameData, List.of(
                    new com.github.laxika.magicalvibes.model.BattlefieldEntryCard(
                            controllerId, controllerId, aura, Zone.LIBRARY, null)));
        } else if (selectedCards.size() == 1 && selectedCards.getFirst().isAura()
                && !libraryRevealChoice.selectedToBattlefieldCloaked()
                && !libraryRevealChoice.selectedToBattlefieldTapped()
                && libraryRevealChoice.battlefieldEntryReplacement() != null) {
            Card aura = selectedCards.getFirst();
            if (!battlefieldEntryBatchSupport.beginSingleAuraHostChoice(
                    gameData, aura, controllerId, libraryRevealChoice.battlefieldEntryReplacement())) {
                remainingCards.add(aura);
            }
        } else if (libraryRevealChoice.selectedToBattlefieldSimultaneously()) {
            List<Permanent> entered = placeCardsOnBattlefieldSimultaneously(gameData, selectedCards, controllerId,
                    libraryRevealChoice.selectedToBattlefieldTapped(),
                    libraryRevealChoice.battlefieldEntryReplacement(),
                    libraryRevealChoice.selectedToBattlefieldCloaked());
            entered.stream().map(Permanent::getId).forEach(selectedPermanentIds::add);
        } else {
            List<Permanent> simultaneouslyEntered = new ArrayList<>();
            for (Card card : selectedCards) {
                Permanent perm = new Permanent(card, Zone.LIBRARY);
                if (libraryRevealChoice.selectedToBattlefieldCloaked()) {
                    perm.setFaceDownAsCloaked();
                }
                if (libraryRevealChoice.selectedToBattlefieldTapped()) {
                    perm.tap();
                }
                if (libraryRevealChoice.battlefieldSelectionFollowUp() != null
                        && libraryRevealChoice.battlefieldSelectionFollowUp().entersAttacking()) {
                    // Its controller chooses what it attacks as it enters (CR 508.4).
                    perm.enterAttacking(true);
                }
                battlefieldEntryService.putPermanentOntoBattlefield(
                        gameData, controllerId, perm, enterTappedTypesSnapshot, simultaneouslyEntered,
                        libraryRevealChoice.battlefieldEntryReplacement());
                simultaneouslyEntered.add(perm);
                selectedPermanentIds.add(perm.getId());
                if (selectedCards.size() == 1 && gameData.pendingEffectResolutionEntry != null) {
                    gameData.pendingEffectResolutionEntry.setChosenPermanentId(perm.getId());
                }

                if (libraryRevealChoice.selectedToBattlefieldCloaked()) {
                    gameLogService.append(gameData, GameLog.text(
                            playerName + " puts a card onto the battlefield face down."));
                } else {
                    gameLogService.append(gameData, GameLog.entersBattlefieldUnder(card, playerName));
                }

                if (!libraryRevealChoice.selectedToBattlefieldCloaked()
                        && card.hasType(CardType.PLANESWALKER) && card.getLoyalty() != null) {
                    perm.setSummoningSick(false);
                }
            }
            battlefieldEntryBatchSupport.processEntries(gameData, simultaneouslyEntered);
            if (!gameData.interaction.isAwaitingInput()) {
                legendRuleService.checkLegendRule(gameData, controllerId);
            }
        }

        queueLibrarySelectionFollowUp(gameData, libraryRevealChoice.battlefieldSelectionFollowUp(),
                selectedPermanentIds);

        // A placed card's "enter as a copy" choice is part of its entering (CR 614.1c), so the rest of
        // the revealed cards wait until it is answered.
        if (gameData.cloneOperation.card != null || !gameData.pendingEntryCopyChoices.isEmpty()) {
            gameData.queueInteraction(new PendingLibraryRevealRemainder(
                    libraryRevealChoice, selectedCards, remainingCards));
            return;
        }

        finishRevealedCards(gameData, libraryRevealChoice, selectedCards, remainingCards);
    }

    /** Whether a revealed card has been taken out of its library and sits in no other zone either. */
    private boolean isTakenFromEveryZone(GameData gameData, Card card) {
        UUID cardId = card.getId();
        return gameData.findExiledCard(cardId) == null
                && gameQueryService.findGraveyardOwnerById(gameData, cardId) == null
                && gameData.playerHands.values().stream().flatMap(List::stream).noneMatch(c -> c.getId().equals(cardId))
                && gameData.playerDecks.values().stream().flatMap(List::stream).noneMatch(c -> c.getId().equals(cardId));
    }

    /**
     * Handles the unchosen cards of a reveal choice once its chosen cards have finished entering
     * (their copy choices, or Whiskervale Forerunner's battlefield-or-hand choice, are answered).
     * Returns {@code false} when none is parked.
     */
    public boolean resumeLibraryRevealRemainder(GameData gameData) {
        PendingLibraryRevealRemainder remainder = gameData.pollPendingInteraction(PendingLibraryRevealRemainder.class);
        if (remainder == null) {
            return false;
        }
        if (remainder.choice().selectedCardMayGoToHandIfBattlefieldDeclined()) {
            putUnchosenOnBottomInRandomOrder(gameData, remainder.choice().playerId(),
                    new ArrayList<>(remainder.remainingCards()));
            finishSearchAndResume(gameData);
            return true;
        }
        finishRevealedCards(gameData, remainder.choice(), new ArrayList<>(remainder.selectedCards()),
                new ArrayList<>(remainder.remainingCards()));
        return true;
    }

    private void finishRevealedCards(GameData gameData, PendingInteraction.LibraryRevealChoice libraryRevealChoice,
                                     List<Card> selectedCards, List<Card> remainingCards) {
        UUID controllerId = libraryRevealChoice.playerId();
        String playerName = gameData.playerIdToName.get(controllerId);

        if (libraryRevealChoice.remainingToGraveyard()) {
            gameData.rulesEvents.together(() -> {
                for (Card card : remainingCards) {
                    graveyardService.addCardToGraveyard(gameData, controllerId, card, Zone.LIBRARY);
                }
            });

            if (selectedCards.isEmpty()) {
                String logEntry = playerName + " puts no cards onto the battlefield. The rest are put into their graveyard.";
                gameLogService.append(gameData, GameLog.text(logEntry));
            } else {
                gameLogService.append(gameData,
                        placedRevealedCardsLog(libraryRevealChoice, playerName, selectedCards)
                                .text(" onto the battlefield. The rest are put into their graveyard.").build());
            }
        } else if (libraryRevealChoice.remainingToExile()) {
            gameData.runAsSingleCardExileBatch(() -> {
                for (Card card : remainingCards) {
                    if (gameData.findExiledCard(card.getId()) == null) {
                        exileService.exileCard(gameData, controllerId, card);
                    }
                }
            });

            if (selectedCards.isEmpty()) {
                gameLogService.append(gameData, GameLog.text(playerName + " puts no cards onto the battlefield. The rest are exiled."));
            } else {
                gameLogService.append(gameData,
                        placedRevealedCardsLog(libraryRevealChoice, playerName, selectedCards)
                                .text(" onto the battlefield. The rest are exiled.").build());
            }
        } else if (libraryRevealChoice.remainingToHand()) {
            for (Card card : remainingCards) {
                gameData.addCardToHand(controllerId, card);
            }

            if (selectedCards.isEmpty()) {
                gameLogService.append(gameData, GameLog.text(
                        playerName + " puts the cards into their hand."));
            } else {
                gameLogService.append(gameData,
                        placedRevealedCardsLog(libraryRevealChoice, playerName, selectedCards)
                                .text(" onto the battlefield and the rest into their hand.").build());
            }
        } else if (libraryRevealChoice.randomRemainingToBottom()) {
            // Shuffle remaining cards and put them on the bottom of the library (Gishath, etc.)
            Collections.shuffle(remainingCards);
            List<Card> deck = gameData.playerDecks.get(controllerId);
            deck.addAll(remainingCards);

            if (selectedCards.isEmpty()) {
                String logEntry = playerName + " puts no cards onto the battlefield. The rest are put on the bottom of their library in a random order.";
                gameLogService.append(gameData, GameLog.text(logEntry));
            } else {
                gameLogService.append(gameData,
                        placedRevealedCardsLog(libraryRevealChoice, playerName, selectedCards)
                                .text(" onto the battlefield. The rest are put on the bottom of their library in a random order.").build());
            }
        } else if (libraryRevealChoice.reorderRemainingToBottom()) {
            List<Card> deck = gameData.playerDecks.get(controllerId);
            if (remainingCards.size() > 1) {
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(
                        controllerId, remainingCards, true, controllerId,
                        "Put these cards on the bottom of your library in any order (first chosen will be closest to the top)."));
                log.info("Game {} - {} puts {} card(s) onto the battlefield, reordering {} remaining",
                        gameData.id, playerName, selectedCards.size(), remainingCards.size());
                return;
            }
            deck.addAll(remainingCards);
            gameLogService.append(gameData,
                    placedRevealedCardsLog(libraryRevealChoice, playerName, selectedCards)
                            .text(" onto the battlefield. The rest are put on the bottom of their library.").build());
        } else {
            List<Card> deck = gameData.playerDecks.get(controllerId);
            deck.addAll(remainingCards);
            LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);

            if (selectedCards.isEmpty()) {
                String logEntry = playerName + " puts no cards onto the battlefield. Library is shuffled.";
                gameLogService.append(gameData, GameLog.text(logEntry));
            } else {
                gameLogService.append(gameData,
                        placedRevealedCardsLog(libraryRevealChoice, playerName, selectedCards)
                                .text(" onto the battlefield. Library is shuffled.").build());
            }
        }

        log.info("Game {} - {} resolves library reveal choice, {} cards to battlefield", gameData.id, playerName, selectedCards.size());

        if (gameData.interaction.isAwaitingInput()) {
            return;
        }

        // Guild Feud: this was one of the two sequential reveals — hand back to the flow before state-based
        // actions, so a legend rule check waits until both reveals and the fight have resolved.
        if (gameData.hasPendingInteraction(PendingGuildFeud.class)
                && guildFeudSupport.onRevealAnswered(gameData, selectedCards)) {
            return;
        }

        finishSearchAndResume(gameData);
    }

    /**
     * Opening of the "puts … onto the battlefield" log line. A cloaked selection enters face down, so the
     * cards' identities stay out of the public log.
     */
    private GameLog.Builder placedRevealedCardsLog(PendingInteraction.LibraryRevealChoice libraryRevealChoice,
                                                   String playerName, List<Card> selectedCards) {
        if (libraryRevealChoice.selectedToBattlefieldCloaked()) {
            return GameLog.builder().text(playerName + " puts "
                    + LibraryRevealSupport.pluralCards(selectedCards.size()) + " face down");
        }
        return appendCards(GameLog.builder().text(playerName + " puts "), selectedCards);
    }

    private void resolveRevealChoiceSplitByType(GameData gameData, UUID controllerId, String playerName,
                                                List<Card> selectedCards, List<Card> remainingCards,
                                                CardType battlefieldType, boolean battlefieldTapped) {
        // A land card that can't enter from the library (Grafdigger's Cage on a creature land) never leaves it,
        // so the "creature cards go to your hand" instruction still finds it there.
        List<Card> blockedCards = selectedCards.stream()
                .filter(card -> gameQueryService.cardHasType(card, battlefieldType, gameData))
                .filter(card -> gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, Zone.LIBRARY))
                .toList();
        List<Card> battlefieldCards = selectedCards.stream()
                .filter(card -> gameQueryService.cardHasType(card, battlefieldType, gameData))
                .filter(card -> !blockedCards.contains(card))
                .toList();
        List<Card> handCards = selectedCards.stream()
                .filter(card -> !gameQueryService.cardHasType(card, battlefieldType, gameData)
                        || (blockedCards.contains(card)
                                && gameQueryService.cardHasType(card, CardType.CREATURE, gameData)))
                .toList();
        remainingCards.addAll(blockedCards.stream().filter(card -> !handCards.contains(card)).toList());

        // The rest go to the bottom before the revealed lands enter, so a land's "enter as a copy"
        // choice (CR 614.1c) is the last thing left when it opens.
        putUnchosenOnBottomInRandomOrder(gameData, controllerId, remainingCards);

        if (!battlefieldCards.isEmpty()) {
            placeCardsOnBattlefieldSimultaneously(gameData, battlefieldCards, controllerId,
                    battlefieldTapped, null, false);
        }
        for (Card card : handCards) {
            gameData.addCardToHand(controllerId, card);
        }
        if (!handCards.isEmpty()) {
            gameLogService.append(gameData,
                    appendCards(GameLog.builder().text(playerName + " reveals "), handCards)
                            .text(" and puts them into their hand.").build());
        }

        finishSearchAndResume(gameData);
    }

    private void putUnchosenOnBottomInRandomOrder(GameData gameData, UUID controllerId, List<Card> remainingCards) {
        if (remainingCards.isEmpty()) {
            return;
        }
        Collections.shuffle(remainingCards);
        gameData.playerDecks.get(controllerId).addAll(remainingCards);
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(controllerId)
                + " puts the unchosen cards on the bottom of their library in a random order."));
    }

    /**
     * Adds {@code cards}, chosen from among looked-at cards to go into {@code ownerId}'s hand, to the parked entry's
     * {@link StepKind#CHOOSE} step, which its {@code LookAtTopCardsEffect} began as nothing: "if you put a card into
     * your hand this way", "if it's legendary". Called as the choice is answered, before the cards move.
     */
    private static void recordChosenIntoHand(GameData gameData, UUID ownerId, List<Card> cards) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (entry == null || cards.isEmpty()) {
            return;
        }
        entry.addToStep(StepKind.CHOOSE, StepOutcome.ofObjects(cards.stream().map(Card::getId).toList(),
                List.of(ownerId), cards.stream()
                        .map(card -> new MovedCard(card.getId(), card.getId(), Zone.HAND, ownerId)).toList()));
    }

    private static List<Card> allCardsMatchingIds(List<Card> cards, List<UUID> ids) {
        Set<UUID> selectedIds = new HashSet<>(ids);
        return cards.stream().filter(card -> selectedIds.contains(card.getId())).toList();
    }

    private void resolveMayPutSelectedCardOntoBattlefieldElseToHand(
            GameData gameData, PendingInteraction.LibraryRevealChoice choice, UUID controllerId,
            List<Card> selectedCards, List<Card> remainingCards) {
        if (!selectedCards.isEmpty()) {
            gameLogService.append(gameData, appendCards(GameLog.builder()
                    .text(gameData.playerIdToName.get(controllerId) + " reveals "), selectedCards).text(".").build());
        }
        // "If you don't put it onto the battlefield, put it into your hand": a card that can't enter
        // (Grafdigger's Cage) goes to hand the same way as on another player's turn.
        if (selectedCards.isEmpty() || !controllerId.equals(gameData.activePlayerId)
                || gameQueryService.isCardBlockedFromEnteringFromZone(gameData, selectedCards.getFirst(), Zone.LIBRARY)) {
            selectedCards.forEach(card -> gameData.addCardToHand(controllerId, card));
            putUnchosenOnBottomInRandomOrder(gameData, controllerId, remainingCards);
            finishSearchAndResume(gameData);
            return;
        }

        // The rest go to the bottom only after the revealed card has been put onto the battlefield,
        // including its "enter as a copy" choice (CR 614.1c), or into its owner's hand.
        gameData.queueInteraction(new PendingLibraryRevealRemainder(choice, selectedCards, remainingCards));
        Card selectedCard = selectedCards.getFirst();
        gameData.playerDecks.get(controllerId).addFirst(selectedCard);
        StackEntry pending = gameData.pendingEffectResolutionEntry;
        Card sourceCard = pending != null ? pending.getCard() : selectedCard;
        UUID sourcePermanentId = pending != null ? pending.getSourcePermanentId() : null;
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                sourceCard,
                controllerId,
                List.of(new LookAtTopCardMayPutMatchingOntoBattlefieldElseToHandEffect(
                        new CardTruePredicate(), false)),
                GameText.builder()
                        .text("Put ")
                        .ref(FaceDownVisibility.ref(gameData, selectedCard))
                        .text(" onto the battlefield?")
                        .build(),
                selectedCard.getId(), null, sourcePermanentId));
        playerInputService.processNextMayAbility(gameData);
    }

    private void handlePsychoticEpisodeChoice(GameData gameData, Player player,
                                              PendingPsychoticEpisodeChoice choice,
                                              List<Card> allRevealedCards,
                                              List<UUID> selectedCardIds) {
        if (selectedCardIds.size() != 1) {
            throw new IllegalStateException("Psychotic Episode requires one card");
        }

        UUID chosenId = selectedCardIds.getFirst();
        Card chosenCard = allRevealedCards.stream()
                .filter(card -> card.getId().equals(chosenId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Invalid Psychotic Episode card"));
        List<Card> deck = gameData.playerDecks.get(choice.targetPlayerId());

        if (chosenId.equals(choice.topCardId())) {
            deck.removeIf(card -> card.getId().equals(chosenId));
        } else {
            gameData.playerHands.get(choice.targetPlayerId()).removeIf(
                    card -> card.getId().equals(chosenId));
        }
        deck.add(chosenCard);

        String targetName = gameData.playerIdToName.get(choice.targetPlayerId());
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " chooses ", chosenCard,
                " to put on the bottom of " + targetName + "'s library."));
        finishSearchAndResume(gameData);
    }

    /**
     * Queues what a library-to-battlefield effect, or a draft onto the battlefield, does next with the permanents it put
     * onto the battlefield: an optional follow-up is a reflexive ability of its own, put on the stack; any other is the
     * next step of the resolving entry, which records the permanents as its picks.
     */
    public void queueLibrarySelectionFollowUp(GameData gameData,
                                               LibrarySelectionFollowUp followUp,
                                               List<UUID> selectedPermanentIds) {
        if (followUp == null || followUp.effect() == null || selectedPermanentIds.isEmpty()
                || !followUp.shouldOffer(gameData, selectedPermanentIds)
                || gameData.pendingEffectResolutionEntry == null) {
            return;
        }

        StackEntry sourceEntry = gameData.pendingEffectResolutionEntry;
        CardEffect followUpEffect = followUp.effect();
        recordSelectedPermanents(sourceEntry, selectedPermanentIds);
        sourceEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(followUpEffect));
    }

    /**
     * The permanents a library-to-battlefield effect put onto the battlefield, on the entry its follow-up resolves
     * in: its picks and, when there is one, its chosen permanent, which the follow-up's effect reads.
     */
    private static void recordSelectedPermanents(StackEntry entry, List<UUID> selectedPermanentIds) {
        entry.recordPicks(selectedPermanentIds);
        if (selectedPermanentIds.size() == 1) {
            entry.setChosenPermanentId(selectedPermanentIds.getFirst());
        }
    }

    private void handleHandSelectionThenLandSelection(GameData gameData, UUID controllerId,
                                                       String playerName, List<Card> selectedCards,
                                                       List<Card> remainingCards) {
        for (Card card : selectedCards) {
            gameData.addCardToHand(controllerId, card);
        }
        if (!selectedCards.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(
                    playerName + " puts a card into their hand."));
        }

        List<Card> landCards = remainingCards.stream()
                .filter(card -> card.hasType(CardType.LAND))
                .toList();
        if (landCards.isEmpty()) {
            gameData.rulesEvents.together(() -> {
                for (Card card : remainingCards) {
                    graveyardService.addCardToGraveyard(gameData, controllerId, card, Zone.LIBRARY);
                }
            });
            gameLogService.append(gameData, GameLog.text(
                    playerName + " puts the remaining cards into their graveyard."));
            finishSearchAndResume(gameData);
            return;
        }

        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                controllerId, new ArrayList<>(remainingCards),
                landCards.stream().map(Card::getId).toList(),
                true, false, false, false, false, 0, null, landCards.size(),
                "You may put any number of land cards from among them onto the battlefield tapped.",
                true, 0, false, false, false, null, false, true));
    }

    private void resolveRevealChoiceToHand(GameData gameData, UUID controllerId, String playerName,
                                              List<Card> selectedCards, List<Card> remainingCards,
                                              boolean reorderRemainingToBottom) {
        resolveRevealChoiceToHand(gameData, controllerId, playerName, selectedCards, remainingCards,
                reorderRemainingToBottom, false, false, false);
    }

    private void resolveRevealChoiceToHand(GameData gameData, UUID controllerId, String playerName,
                                              List<Card> selectedCards, List<Card> remainingCards,
                                              boolean reorderRemainingToBottom, boolean remainingToGraveyard,
                                              boolean remainingToExile) {
        resolveRevealChoiceToHand(gameData, controllerId, playerName, selectedCards, remainingCards,
                reorderRemainingToBottom, remainingToGraveyard, remainingToExile, false);
    }

    private void resolveRevealChoiceToHand(GameData gameData, UUID controllerId, String playerName,
                                              List<Card> selectedCards, List<Card> remainingCards,
                                              boolean reorderRemainingToBottom, boolean remainingToGraveyard,
                                              boolean remainingToExile, boolean randomRemainingToBottom) {
        resolveRevealChoiceToHand(gameData, controllerId, playerName, selectedCards, remainingCards,
                reorderRemainingToBottom, remainingToGraveyard, remainingToExile,
                randomRemainingToBottom, false, null, 0, 0, true);
    }

    private void resolveRevealChoiceToHand(GameData gameData, UUID controllerId, String playerName,
                                              List<Card> selectedCards, List<Card> remainingCards,
                                              boolean reorderRemainingToBottom, boolean remainingToGraveyard,
                                              boolean remainingToExile, boolean randomRemainingToBottom,
                                              boolean gainLifeEqualToSelectedCardManaValue,
                                              StackEntry sourceEntry,
                                              int lifeLossPerSelectedCard,
                                              int lifePaymentPerSelectedCard, boolean revealSelected) {
        // Put selected cards into hand
        for (Card card : selectedCards) {
            gameData.addCardToHand(controllerId, card);
        }

        if (gainLifeEqualToSelectedCardManaValue && !selectedCards.isEmpty()) {
            Card chosenCard = selectedCards.getFirst();
            int manaValue = gameData.manaValueOf(chosenCard);
            if (manaValue > 0) {
                if (sourceEntry != null && sourceEntry.getCard() != null) {
                    lifeSupport.applyGainLife(gameData, controllerId, manaValue,
                            sourceEntry.getCard().getName(), sourceEntry.getCard(), sourceEntry.getEntryType());
                } else {
                    lifeSupport.applyGainLife(gameData, controllerId, manaValue);
                }
            }
        }

        // Rest exiled (Browse): one card to hand, the others exiled face up.
        if (remainingToExile) {
            // A card put into a hand unrevealed stays hidden (CR 400.2): the line doesn't name it.
            if (!selectedCards.isEmpty() && revealSelected) {
                gameLogService.append(gameData,
                        appendCards(GameLog.builder().text(playerName + " puts "), selectedCards)
                                .text(" into their hand.").build());
            } else if (!selectedCards.isEmpty()) {
                gameLogService.append(gameData, GameLog.text(playerName + " puts "
                        + (selectedCards.size() == 1 ? "a card" : selectedCards.size() + " cards")
                        + " into their hand."));
            }
            gameData.runAsSingleCardExileBatch(() -> {
                for (Card card : remainingCards) {
                    exileService.exileCard(gameData, controllerId, card);
                }
            });
            if (!remainingCards.isEmpty()) {
                gameLogService.append(gameData,
                        appendCards(GameLog.builder().text(playerName + " exiles "), remainingCards)
                                .text(".").build());
            }
            log.info("Game {} - {} puts {} card(s) to hand, {} exiled", gameData.id, playerName, selectedCards.size(), remainingCards.size());
            finishSearchAndResume(gameData);
            return;
        }

        // Log the result
        if (remainingToGraveyard) {
            if (!selectedCards.isEmpty()) {
                String countWord = selectedCards.size() == 1 ? "one card" : selectedCards.size() + " cards";
                String logEntry = playerName + " puts " + countWord + " into their hand and the rest into their graveyard.";
                gameLogService.append(gameData, GameLog.text(logEntry));
            }
        } else if (selectedCards.isEmpty()) {
            String logEntry = playerName + " does not reveal any creature cards.";
            gameLogService.append(gameData, GameLog.text(logEntry));
        } else if (!revealSelected) {
            gameLogService.append(gameData, GameLog.text(playerName + " puts " + selectedCards.size()
                    + " card(s) into their hand."));
        } else if (randomRemainingToBottom) {
            gameLogService.append(gameData,
                    appendCards(GameLog.builder().text(playerName + " puts "), selectedCards)
                            .text(" into their hand. The rest are put on the bottom of their library in a random order.")
                            .build());
        } else {
            gameLogService.append(gameData,
                    appendCards(GameLog.builder().text(playerName + " reveals "), selectedCards)
                            .text(" and puts them into their hand.").build());
        }

        // Handle remaining cards
        if (remainingToGraveyard) {
            List<Card> entered = graveyardService.addCardsFromLibraryToGraveyard(gameData, controllerId, remainingCards);
            if (sourceEntry != null && sourceEntry.isRecordLibraryGraveyardCount()) {
                sourceEntry.setEventValue(entered.size());
            }
            gainLifeForGreatestPowerOfGraveyardCards(gameData, controllerId, entered, sourceEntry);
            applySelectionLifeLoss(gameData, controllerId, selectedCards.size(),
                    lifeLossPerSelectedCard, sourceEntry);
            applySelectionLifePayment(gameData, controllerId, selectedCards.size(),
                    lifePaymentPerSelectedCard, sourceEntry);
            log.info("Game {} - {} puts {} card(s) to hand, {} to graveyard", gameData.id, playerName, selectedCards.size(), remainingCards.size());

            // Resume resolving remaining effects on the same spell/ability
            // (e.g. Dark Bargain: "Look at top 3, put 2 to hand, rest to graveyard. Deals 2 damage to you.")
            finishSearchAndResume(gameData);
            return;
        }

        if (randomRemainingToBottom) {
            if (!remainingCards.isEmpty()) {
                Collections.shuffle(remainingCards);
                gameData.playerDecks.get(controllerId).addAll(remainingCards);
            }
            log.info("Game {} - {} puts {} card(s) to hand, {} to bottom randomly",
                    gameData.id, playerName, selectedCards.size(), remainingCards.size());
            finishSearchAndResume(gameData);
            return;
        }

        if (reorderRemainingToBottom && remainingCards.size() > 1) {
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(
                    controllerId, remainingCards, true, controllerId,
                    "Put these cards on the bottom of your library in any order (first chosen will be closest to the top)."));
            log.info("Game {} - {} reveals {} creature cards to hand, reordering {} remaining",
                    gameData.id, playerName, selectedCards.size(), remainingCards.size());
            return;
        }

        if (!remainingCards.isEmpty()) {
            List<Card> deck = gameData.playerDecks.get(controllerId);
            deck.addAll(remainingCards);
        }

        log.info("Game {} - {} reveals {} creature cards to hand", gameData.id, playerName, selectedCards.size());
        finishSearchAndResume(gameData);
    }

    /**
     * The life a library reveal choice's answer makes a player pay or lose for the cards chosen: Sword-Point
     * Diplomacy's opponent paying for each card denied, Moonlight Bargain's controller paying for each card kept, or
     * Search for Blex's controller losing life for the cards put into hand. Paying life is losing it (CR 119.4), and
     * Lich's Duel Mastery replaces each such loss with its sacrifice once its shields are gone, whose death
     * replacements are chosen before anything changes (CR 616.1). So when the answer has such a life change, it is
     * completed in a window that asks those questions before the first card moves, and is answered again once they
     * are chosen.
     *
     * @return {@code true} when the answer was completed here (or stopped to ask)
     */
    private boolean asksSelectionLifeChangeFirst(GameData gameData, Player player,
                                                 PendingInteraction.LibraryRevealChoice choice, List<UUID> cardIds) {
        int cost = choice.lifeCostPerSelection();
        if (cost <= 0 || cardIds.isEmpty()) {
            return false;
        }
        UUID payerId;
        int amount;
        int times;
        if (choice.beneficiaryPlayerId() != null) {
            payerId = gameData.orderedPlayerIds.stream()
                    .filter(id -> !id.equals(choice.beneficiaryPlayerId()))
                    .findFirst()
                    .orElse(null);
            amount = cost;
            times = cardIds.size();
        } else if (choice.selectedToHand() && choice.remainingToGraveyard() && !choice.remainingToExile()
                && !choice.selectLandsAfterHand() && !choice.selectedToTop() && !choice.selectedToManifest()
                && !choice.selectedCardMayGoToHandIfBattlefieldDeclined()) {
            payerId = choice.playerId();
            amount = choice.payLifePerSelection() ? cost : cost * cardIds.size();
            times = choice.payLifePerSelection() ? cardIds.size() : 1;
        } else {
            return false;
        }
        if (payerId == null) {
            return false;
        }
        permanentChoiceHandlerService.runAskingDeathReplacementsFirst(gameData, () -> {
            lifeSupport.askBeforeRepeatedLifeLossesThatFollowAChange(gameData, payerId, amount, times);
            completeLibraryRevealChoice(gameData, player, choice, cardIds);
        }, new GameData.InteractionAnswerReplay(player, choice, new InteractionAnswer.CardsChosen(cardIds)));
        return true;
    }

    private void applySelectionLifeLoss(GameData gameData, UUID controllerId, int selectedCount,
                                        int lifeLossPerSelectedCard, StackEntry sourceEntry) {
        int lifeLoss = selectedCount * lifeLossPerSelectedCard;
        if (lifeLoss <= 0) {
            return;
        }
        String sourceName = sourceEntry != null && sourceEntry.getCard() != null
                ? sourceEntry.getCard().getName()
                : "library choice";
        lifeSupport.applyLifeLoss(gameData, controllerId, lifeLoss, sourceName);
    }

    private void gainLifeForGreatestPowerOfGraveyardCards(
            GameData gameData, UUID controllerId, List<Card> cards, StackEntry sourceEntry) {
        if (sourceEntry == null
                || !sourceEntry.isGainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard()) {
            return;
        }
        int greatestPower = cards.stream()
                .filter(card -> gameQueryService.cardHasType(card, CardType.CREATURE, gameData))
                .map(card -> gameQueryService.getEffectiveCardPower(gameData, card))
                .filter(java.util.Objects::nonNull)
                .mapToInt(power -> Math.max(0, power))
                .max()
                .orElse(0);
        if (greatestPower > 0) {
            lifeSupport.applyGainLife(gameData, controllerId, greatestPower,
                    sourceEntry.getCard().getName(), sourceEntry.getCard(), sourceEntry.getEntryType());
        }
    }

    private void applySelectionLifePayment(GameData gameData, UUID controllerId, int selectedCount,
                                           int lifePaymentPerSelectedCard, StackEntry sourceEntry) {
        if (lifePaymentPerSelectedCard <= 0) {
            return;
        }
        String sourceName = sourceEntry != null && sourceEntry.getCard() != null
                ? sourceEntry.getCard().getName()
                : "library choice";
        for (int i = 0; i < selectedCount; i++) {
            lifeSupport.applyLifePayment(gameData, controllerId, lifePaymentPerSelectedCard, sourceName);
        }
    }

    private void handleMemoriesReturningChoice(GameData gameData, List<Card> allRevealedCards,
                                                List<UUID> selectedCardIds) {
        memoriesReturningEffectHandler.completeCardChoice(gameData, allRevealedCards, selectedCardIds);
        finishSearchAndResume(gameData);
    }

    /**
     * Phyrexian Portal: the controller has searched the pile they kept. The selected card goes to their
     * hand and every other card of the pile goes back into their library, which is then shuffled. The
     * search names no quality (CR 701.23b does not apply), so one card must be found from a nonempty
     * pile. The searched card is not named in the log, since the library is hidden.
     */
    private void handlePortalPileSearch(GameData gameData, List<Card> pileCards,
                                        List<UUID> selectedCardIds, UUID controllerId) {
        gameData.clearPendingInteractions(PendingPortalPileSearch.class);

        String playerName = gameData.playerIdToName.get(controllerId);
        Set<UUID> chosenIds = new HashSet<>(selectedCardIds);
        List<Card> deck = gameData.playerDecks.computeIfAbsent(controllerId, k -> new ArrayList<>());
        for (Card card : pileCards) {
            if (chosenIds.contains(card.getId())) {
                gameData.addCardToHand(controllerId, card);
                gameLogService.append(gameData, GameLog.text(playerName + " puts a card into their hand."));
            } else {
                deck.add(card);
            }
        }
        LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
        gameLogService.append(gameData,
                GameLog.text(playerName + " shuffles the rest of the pile into their library."));

        finishSearchAndResume(gameData);
    }

    private void handleReturnExiledWithSourceCard(GameData gameData, List<Card> allRevealedCards,
                                                  List<UUID> selectedCardIds, UUID controllerId) {
        PendingReturnExiledWithSourceCard pending =
                gameData.peekPendingInteraction(PendingReturnExiledWithSourceCard.class);
        gameData.clearPendingInteractions(PendingReturnExiledWithSourceCard.class);

        if (pending != null && pending.toBattlefield()) {
            UUID returnControllerId = pending.controllerId() != null ? pending.controllerId() : controllerId;
            Set<UUID> chosenIds = new HashSet<>(selectedCardIds);
            for (Card card : allRevealedCards) {
                if (chosenIds.contains(card.getId())) {
                    returnCardExiledWithSourceToBattlefieldEffectHandler.returnToBattlefield(
                            gameData, returnControllerId, card, "exile", pending.grantedSubtype(),
                            pending.enterTapped(), pending.enterAttacking(), pending.grantHaste(),
                            pending.battlefieldEntryReplacement());
                    break;
                }
            }
            finishSearchAndResume(gameData);
            return;
        }

        Set<UUID> selectedIds = new HashSet<>(selectedCardIds);
        for (Card card : allRevealedCards) {
            if (selectedIds.contains(card.getId())) {
                putCardExiledWithSourceIntoHandEffectHandler.putIntoHand(
                        gameData, controllerId, card, pending != null && pending.toOwnersHand());
                break;
            }
        }

        finishSearchAndResume(gameData);
    }

    /**
     * Rejects a punisher reveal answer (Sword-Point Diplomacy) that denies more cards than the
     * choosing opponent can pay life for. Called both before the prompt is cleared — so a rejected
     * answer leaves it standing — and again inside the branch as defence.
     */
    private void requirePunisherLifeAffordable(GameData gameData, int selectedCount,
                                               UUID controllerId, int lifeCost) {
        UUID opponentId = gameData.orderedPlayerIds.stream()
                .filter(id -> !id.equals(controllerId))
                .findFirst()
                .orElseThrow();
        int totalLifeCost = selectedCount * lifeCost;
        int opponentLife = gameData.playerLifeTotals.get(opponentId);
        if (totalLifeCost > opponentLife) {
            throw new IllegalStateException("Not enough life to pay for " + selectedCount
                    + " cards (need " + totalLifeCost + ", have " + opponentLife + ")");
        }
    }

    private boolean isControllerLifePaymentChoice(PendingInteraction.LibraryRevealChoice choice) {
        return choice.lifeCostPerSelection() > 0
                && choice.payLifePerSelection();
    }

    private void requireControllerLifeAffordable(GameData gameData, int selectedCount,
                                                 UUID controllerId, int lifeCost) {
        int totalLifeCost = selectedCount * lifeCost;
        if (!gameQueryService.canPlayerLoseLife(gameData, controllerId)) {
            throw new IllegalStateException("Not enough life to pay for " + selectedCount
                    + " cards (need " + totalLifeCost + ", have " + gameData.getLife(controllerId) + ")");
        }
        // Each card is a separate payment (CR 119.4): it needs the life total to cover its own amount at
        // that moment, and a life-loss multiplier such as Bloodletter of Aclazotz's shrinks what is left.
        int multiplier = gameQueryService.opponentLifeLossMultiplier(gameData, controllerId);
        int remainingLife = gameData.getLife(controllerId);
        for (int i = 0; i < selectedCount; i++) {
            if (lifeCost > remainingLife) {
                throw new IllegalStateException("Not enough life to pay for " + selectedCount
                        + " cards (need " + totalLifeCost + ", have " + gameData.getLife(controllerId) + ")");
            }
            remainingLife -= lifeCost * multiplier;
        }
    }

    private void handlePunisherRevealChoice(GameData gameData, List<Card> allRevealedCards,
                                              List<UUID> selectedCardIds,
                                              UUID controllerId, int lifeCost) {

        String controllerName = gameData.playerIdToName.get(controllerId);

        // Determine the opponent (the player who made the choice)
        UUID opponentId = gameData.orderedPlayerIds.stream()
                .filter(id -> !id.equals(controllerId))
                .findFirst()
                .orElseThrow();
        String opponentName = gameData.playerIdToName.get(opponentId);

        requirePunisherLifeAffordable(gameData, selectedCardIds.size(), controllerId, lifeCost);
        int totalLifeCost = selectedCardIds.size() * lifeCost;

        // Separate selected (denied) cards from unselected (to hand)
        Set<UUID> deniedIds = new HashSet<>(selectedCardIds);
        List<Card> toHand = new ArrayList<>();
        List<Card> toExile = new ArrayList<>();
        for (Card card : allRevealedCards) {
            if (deniedIds.contains(card.getId())) {
                toExile.add(card);
            } else {
                toHand.add(card);
            }
        }

        // Opponent pays life for each denied card; each card is its own payment, so life-payment
        // triggers and replacements apply per card.
        StackEntry punisherSource = gameData.pendingEffectResolutionEntry;
        String punisherSourceName = punisherSource != null && punisherSource.getCard() != null
                ? punisherSource.getCard().getName() : "a denied card";
        for (int i = 0; i < toExile.size(); i++) {
            lifeSupport.applyLifePayment(gameData, opponentId, lifeCost, punisherSourceName);
        }

        // Cards not denied go to controller's hand
        for (Card card : toHand) {
            gameData.addCardToHand(controllerId, card);
        }
        if (!toHand.isEmpty()) {
            gameLogService.append(gameData,
                    appendCards(GameLog.builder().text(controllerName + " puts "), toHand)
                            .text(" into their hand.").build());
        }

        // Denied cards are exiled
        gameData.runAsSingleCardExileBatch(() -> {
            for (Card card : toExile) {
                exileService.exileCard(gameData, controllerId, card);
            }
        });
        if (!toExile.isEmpty()) {
            gameLogService.append(gameData,
                    appendCards(GameLog.builder().text(controllerName + " exiles "), toExile)
                            .text(".").build());
        }

        log.info("Game {} - Punisher reveal resolved: {} to hand, {} exiled ({} paid {} life)",
                gameData.id, toHand.size(), toExile.size(), opponentName,
                totalLifeCost * gameQueryService.opponentLifeLossMultiplier(gameData, opponentId));

        finishSearchAndResume(gameData);
    }

    /** Appends {@code cards} as comma-separated card segments (each hoverable) to {@code builder}. */
    private static GameLog.Builder appendCards(GameLog.Builder builder, List<Card> cards) {
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) {
                builder.text(", ");
            }
            builder.card(cards.get(i));
        }
        return builder;
    }
}
