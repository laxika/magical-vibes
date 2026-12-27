package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPicks;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * "Search your graveyard and library for any number of matching cards, exile them, then shuffle" (Chandra, Heart of
 * Fire's −9): the graveyard's matches are chosen first, then the library is searched. The library search is recorded
 * whatever it finds, its library shuffled even when empty, and a prevented library search still shuffles.
 */
@Component
@RequiredArgsConstructor
public class ExileMatchingCardsFromGraveyardAndLibrarySupport {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PermanentRemovalService permanentRemovalService;
    private final ExileService exileService;
    private final PlayerInputService playerInputService;
    private final LibrarySearchSupport librarySearchSupport;
    private final GameLogService gameLogService;

    /** Asks which graveyard cards are exiled, and once {@code entry} has the answer exiles them and searches the library. */
    public void resolve(GameData gameData, StackEntry entry, CardPredicate filter) {
        UUID controllerId = entry.getControllerId();
        CardPicks chosen = entry.takeCardPicks(entry.getResolvingEffectIndex());
        if (chosen != null) {
            exileThenSearch(gameData, controllerId, filter, chosen.answer());
            return;
        }
        List<Card> matchingGraveyardCards = gameData.playerGraveyards
                .getOrDefault(controllerId, List.of()).stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, filter, null, gameData, controllerId))
                .toList();

        if (!matchingGraveyardCards.isEmpty()) {
            entry.setProgress(CardPicks.asking(entry.getResolvingEffectIndex()));
            playerInputService.beginMultiGraveyardChoice(gameData, controllerId,
                    matchingGraveyardCards, matchingGraveyardCards.size(),
                    "Choose any number of matching cards from your graveyard to exile.");
            return;
        }

        beginLibrarySearch(gameData, controllerId, filter);
    }

    private void exileThenSearch(GameData gameData, UUID controllerId, CardPredicate filter, List<UUID> cardIds) {
        // The cards the library search that follows finds are exiled in the same event.
        gameData.openExileBatch();
        for (UUID cardId : cardIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
            if (card == null) {
                continue;
            }
            permanentRemovalService.removeCardFromGraveyardById(gameData, cardId);
            exileService.exileCard(gameData, controllerId, card);
            grantCastPermission(gameData, controllerId, card);
            gameLogService.append(gameData, GameLog.textCardText(
                    gameData.playerIdToName.get(controllerId) + " exiles ", card, " from their graveyard."));
        }

        if (!beginLibrarySearch(gameData, controllerId, filter)) {
            gameData.closeExileBatch();
        }
    }

    /** Whether the search is waiting for its searcher to choose. */
    private boolean beginLibrarySearch(GameData gameData, UUID controllerId, CardPredicate filter) {
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) {
            return false;
        }

        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true,
                    gameData.playerIdToName.get(controllerId) + " searches their library but it is empty. Library is shuffled.");
            return false;
        }

        List<Card> matchingCards = begun.searchableCards(gameData).stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, filter, null, gameData, controllerId))
                .toList();
        if (matchingCards.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, gameData.playerIdToName.get(controllerId)
                    + " searches their library but finds no matching cards. Library is shuffled.");
            return false;
        }

        String prompt = "Search your library for matching cards to exile (any number).";
        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun,
                LibrarySearchParams.builder(controllerId, new ArrayList<>(matchingCards))
                        .remainingCount(matchingCards.size())
                        .canFailToFind(true)
                        .destination(LibrarySearchDestination.EXILE_PLAYABLE_ANY_NUMBER)
                        .limits(SearchLimits.matching(filter))
                        .build(),
                prompt, true);
        return true;
    }

    public static void grantCastPermission(GameData gameData, UUID controllerId, Card card) {
        gameData.grantExilePlayPermission(card.getId(), controllerId, Duration.UNTIL_END_OF_TURN);
        gameData.updateExilePlayPermission(card.getId(),
                granted -> CastingPermissionService.castOnly(card, granted));
    }
}
