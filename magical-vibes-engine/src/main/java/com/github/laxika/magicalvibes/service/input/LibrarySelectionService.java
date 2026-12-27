package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LibrarySearchSupport;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The picks of a library search that only selects ({@link LibrarySearchParams#onlySelects()}): one card is found at a
 * time within the search's {@link SearchLimits}, and every card found stays where it is, offered no more. One part of
 * the search follows another ({@link LibrarySearchParams#laterParts()}). When the search is over, the cards it found are
 * recorded as the parked entry's {@link StepKind#SEARCH} step and the resolution goes on with the steps behind the
 * search, which move the cards together and shuffle. The search itself never shuffles.
 *
 * <p>Under an Opposition Agent each card found is exiled as it is found, so the following steps don't see it.
 */
@Service
@RequiredArgsConstructor
public class LibrarySelectionService {

    private final LibrarySearchSupport librarySearchSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final InputCompletionService inputCompletionService;
    private final GameLogService gameLogService;
    private final GraveyardService graveyardService;
    private final ExileService exileService;

    /** Finds the offered card at {@code cardIndex}, or none more for -1; the answer has been validated. */
    void answer(GameData gameData, Player player, PendingInteraction.LibrarySearch search, int cardIndex) {
        LibrarySearchParams params = search.params();
        if (cardIndex < 0) {
            gameLogService.append(gameData, GameLog.text(player.getUsername() + " chooses not to take a card."));
            goOn(gameData, params);
            return;
        }
        UUID ownerId = params.libraryOwnerId();
        List<Card> library = gameData.playerDecks.get(ownerId);
        Card chosen = params.cards().get(cardIndex);
        List<Card> zone = contains(library, chosen) ? library : gameData.playerGraveyards.get(ownerId);
        if (!contains(zone, chosen)) {
            throw new IllegalStateException("Chosen card not found in library");
        }
        if (params.decisionPlayerId() != null && !params.decisionPlayerId().equals(params.playerId())) {
            exileUnderOppositionAgent(gameData, player, search, chosen, zone, ownerId);
        }

        List<Card> found = new ArrayList<>(params.found());
        found.add(chosen);
        LibrarySearchParams advanced = params.toBuilder().found(found)
                .remainingCount(params.remainingCount() - 1)
                .castOnlyCardIds(Set.of())
                .build();
        if (advanced.remainingCount() > 0) {
            // A later pick is of the same search, so it keeps to the cards the search could find as it began.
            List<Card> offered = librarySearchSupport.stillFindable(gameData, params.limits(),
                    params.cards().stream()
                            .filter(card -> (contains(library, card) || contains(gameData.playerGraveyards.get(ownerId), card))
                                    && !params.castOnlyCardIds().contains(card.getId()))
                            .toList(),
                    found, ownerId);
            if (!offered.isEmpty()) {
                librarySearchSupport.offerPick(gameData, advanced.withCards(offered),
                        params.prompt() + " (" + advanced.remainingCount() + " remaining).");
                return;
            }
            gameLogService.append(gameData, GameLog.text(
                    player.getUsername() + " finds no more matching cards."));
        }
        goOn(gameData, advanced);
    }

    /**
     * The part of the search {@code params} are at is over: the next one that can find something is offered, or the
     * search ends, what it found is recorded and the resolution goes on.
     */
    void goOn(GameData gameData, LibrarySearchParams params) {
        LibrarySearchParams next = librarySearchSupport.atNextPart(gameData, params);
        if (!next.cards().isEmpty()) {
            librarySearchSupport.offerPick(gameData, next, next.partPrompt());
            return;
        }
        librarySearchSupport.recordFound(gameData, Objects.requireNonNull(gameData.pendingEffectResolutionEntry,
                "A search belongs to a parked resolution"), next);
        inputCompletionService.finish(gameData);
    }

    /** Offers a search's cards again or its next ones, to an opposing Opposition Agent's player if there is one. */
    void begin(GameData gameData, PendingInteraction.LibrarySearch search) {
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                librarySearchSupport.applyOppositionAgentControl(gameData, search.params()),
                search.messagePrompt(), search.messageCanFailToFind()));
    }

    /**
     * Opposition Agent: the searching opponent exiles the card found, and the Agent's controller
     * ({@code player}, who made the choice) may play it for as long as it remains exiled.
     */
    void exileUnderOppositionAgent(GameData gameData, Player player, PendingInteraction.LibrarySearch search,
                                   Card chosenCard, List<Card> sourceZone, UUID zoneOwnerId) {
        if (!sourceZone.removeIf(card -> card.getId().equals(chosenCard.getId()))) {
            throw new IllegalStateException("Chosen card not found in library");
        }
        if (sourceZone == gameData.playerGraveyards.get(zoneOwnerId)) {
            graveyardService.notifyCardsLeftGraveyard(gameData, zoneOwnerId, chosenCard);
        }
        exileService.exileCard(gameData, zoneOwnerId, chosenCard);
        gameData.grantExilePlayPermission(chosenCard.getId(), search.decidingPlayerId(), Duration.PERMANENT);
        // "You may spend mana as though it were mana of any color to cast them": not {C} (CR 107.4c).
        gameData.updateExilePlayPermission(chosenCard.getId(),
                granted -> granted.withManaSpending(AnyManaSpending.AS_THOUGH_ANY_COLOR));
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " exiles ", chosenCard, " and may play it for as long as it remains exiled."));
    }

    private static boolean contains(List<Card> zone, Card card) {
        return zone != null && zone.stream().anyMatch(inZone -> inZone.getId().equals(card.getId()));
    }
}
