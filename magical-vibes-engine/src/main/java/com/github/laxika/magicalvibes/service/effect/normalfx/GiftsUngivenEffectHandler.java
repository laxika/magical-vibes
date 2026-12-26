package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingPileSeparation;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GiftsUngivenEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link GiftsUngivenEffect}: the controller searches their library for up to four
 * matching cards with different names and reveals them, then an opponent chooses two of them for
 * the graveyard while the rest go to the controller's hand or onto the battlefield tapped.
 *
 * <p>The search runs with {@link LibrarySearchDestination#GIFTS_UNGIVEN_POOL}, which keeps the found
 * cards out of every zone until the opponent has decided ({@code LibraryChoiceHandlerService});
 * the chooser and final destination are carried on a {@link PendingPileSeparation} queued here so
 * the opponent stays the targeted player rather than being re-derived at completion time. A search that finds
 * nothing is still recorded and shuffles; a prevented search still shuffles ("Then shuffle").
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GiftsUngivenEffectHandler implements NormalEffectHandlerBean {

    private final LibrarySearchSupport librarySearchSupport;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GiftsUngivenEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        GiftsUngivenEffect giftsEffect = (GiftsUngivenEffect) effect;
        UUID controllerId = entry.getControllerId();
        UUID opponentId = giftsEffect.targetOpponent()
                ? entry.getTargetId()
                : gameData.orderedPlayerIds.stream()
                        .filter(playerId -> !playerId.equals(controllerId))
                        .findFirst()
                        .orElse(null);
        if (opponentId == null || opponentId.equals(controllerId)) return;
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) return;

        String playerName = gameData.playerIdToName.get(controllerId);
        List<Card> matchingCards = begun.searchableCards(gameData).stream()
                .filter(card -> giftsEffect.filterPredicate() == null
                        || predicateEvaluationService.matchesCardPredicate(
                                card, giftsEffect.filterPredicate(), null, gameData, controllerId))
                .toList();
        if (matchingCards.isEmpty()) {
            String cardDescription = giftsEffect.filterPredicate() == null
                    ? "cards" : CardPredicateUtils.describeFilter(giftsEffect.filterPredicate());
            librarySearchSupport.endSearch(gameData, begun, true, playerName + " searches their library but finds no "
                    + cardDescription + ". Library is shuffled.");
            return;
        }

        gameData.queueInteraction(new PendingPileSeparation(controllerId, opponentId,
                List.of(), Map.of(), List.of(), List.of(), giftsEffect.disposition()));

        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun,
                LibrarySearchParams.builder(controllerId, new ArrayList<>(matchingCards))
                        .remainingCount(4)
                        .reveals(true)
                        .canFailToFind(true)
                        .destination(LibrarySearchDestination.GIFTS_UNGIVEN_POOL)
                        .limits(SearchLimits.matching(giftsEffect.filterPredicate())
                                .together(SearchLimits.Together.DIFFERENT_NAMES))
                        .build(),
                "Search your library for a "
                        + (giftsEffect.filterPredicate() == null
                        ? "card" : CardPredicateUtils.describeFilter(giftsEffect.filterPredicate()))
                        + " with a different name to reveal (4 remaining).", true);

        log.info("Game {} - {} begins a Gifts-style library search", gameData.id, playerName);
    }
}
