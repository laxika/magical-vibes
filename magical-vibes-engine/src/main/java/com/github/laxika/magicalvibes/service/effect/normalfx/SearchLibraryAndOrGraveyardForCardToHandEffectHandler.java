package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryAndOrGraveyardForCardToHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Offers one matching card the controller owns from the effect's zones: their library (unless a rule prevents the
 * search), graveyard, cards outside the game (judged as they are: no effect of the game applies to them, CR 400.11)
 * and face-up exile (a face-down card has no characteristics to match, CR 406.3). When the library can be searched
 * with another zone, the player first chooses whether to search it ({@code AndOrSearchZonesChoice}).
 */
@Component
@RequiredArgsConstructor
public class SearchLibraryAndOrGraveyardForCardToHandEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final LibrarySearchSupport librarySearchSupport;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SearchLibraryAndOrGraveyardForCardToHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        SearchLibraryAndOrGraveyardForCardToHandEffect search =
                (SearchLibraryAndOrGraveyardForCardToHandEffect) effect;
        UUID playerId = entry.getControllerId();
        Set<Zone> zones = search.zones();
        boolean searchesLibrary = zones.contains(Zone.LIBRARY);
        // A library searched with other zones is offered only when it can be searched, and is begun when the player
        // chooses it; a library searched alone is begun now (a prevented "then shuffle" still shuffles).
        LibrarySearchSupport.BegunSearch begun = null;
        boolean librarySearchAllowed;
        if (searchesLibrary && zones.size() == 1) {
            begun = librarySearchSupport.beginSearch(gameData, playerId,
                    search.shuffleAfterSearch() && !search.optional());
            librarySearchAllowed = begun != null;
        } else {
            librarySearchAllowed = searchesLibrary && librarySearchSupport.maySearch(gameData, playerId, playerId);
        }
        CardPredicate filter = search.filter();

        Map<UUID, Card> pool = new LinkedHashMap<>();
        Set<UUID> libraryCardIds = new LinkedHashSet<>();
        Set<UUID> outsideGameCardIds = new LinkedHashSet<>();
        Set<UUID> exileCardIds = new LinkedHashSet<>();
        List<Card> deck = gameData.playerDecks.get(playerId);
        if (librarySearchAllowed && deck != null) {
            int topLimit = librarySearchSupport.opponentSearchTopCardsLimit(gameData, playerId);
            // A card with all card names can be found in a library in place of any card searched for (MB2 504 ruling).
            for (Card card : deck.stream().limit(Math.min(topLimit, deck.size())).toList()) {
                if (card.hasAllCardNames() || matches(gameData, card, filter, playerId)) {
                    pool.putIfAbsent(card.getId(), card);
                    libraryCardIds.add(card.getId());
                }
            }
        }
        if (zones.contains(Zone.GRAVEYARD)) {
            for (Card card : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
                if (matches(gameData, card, filter, playerId)) {
                    pool.putIfAbsent(card.getId(), card);
                }
            }
        }
        if (zones.contains(Zone.OUTSIDE_GAME)) {
            for (Card card : OutsideGameCards.view(gameData, playerId)) {
                if (matches(null, card, filter, playerId) && pool.putIfAbsent(card.getId(), card) == null) {
                    outsideGameCardIds.add(card.getId());
                }
            }
        }
        if (zones.contains(Zone.EXILE)) {
            synchronized (gameData.exiledCards) {
                for (ExiledCardEntry exiled : gameData.exiledCards) {
                    if (playerId.equals(exiled.ownerId()) && !exiled.faceDown()
                            && matches(gameData, exiled.card(), filter, playerId)
                            && pool.putIfAbsent(exiled.card().getId(), exiled.card()) == null) {
                        exileCardIds.add(exiled.card().getId());
                    }
                }
            }
        }

        String playerName = gameData.playerIdToName.get(playerId);
        String cardLabel = CardPredicateUtils.describeFilter(filter);
        UUID oppositionAgentControllerId = librarySearchAllowed
                ? librarySearchSupport.oppositionAgentControllerId(gameData, playerId)
                : null;
        PendingInteraction.SearchLibraryAndOrGraveyardChoice choice =
                new PendingInteraction.SearchLibraryAndOrGraveyardChoice(
                        playerId, new ArrayList<>(pool.values()), libraryCardIds, Set.of(), outsideGameCardIds,
                        librarySearchAllowed, cardLabel, LibrarySearchDestination.HAND, null, null, 0,
                        1, false, search.shuffleAfterSearch(), oppositionAgentControllerId,
                        exileCardIds, search.optional());
        Set<Zone> otherZones = EnumSet.noneOf(Zone.class);
        otherZones.addAll(zones);
        otherZones.remove(Zone.LIBRARY);
        if (librarySearchAllowed && !otherZones.isEmpty()) {
            // "And/or": the player chooses whether the library is among the zones searched (CR 701.23a).
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.AndOrSearchZonesChoice(choice,
                    otherZones));
            return;
        }
        if (pool.isEmpty()) {
            if (!searchesLibrary) {
                gameLogService.append(gameData, GameLog.text(playerName + " finds no " + cardLabel + " "
                        + whereNotSearched(zones) + "."));
                return;
            }
            // "If you search your library this way, shuffle": a library that couldn't be searched isn't shuffled.
            if (begun != null) {
                boolean shuffled = deck != null && search.shuffleAfterSearch();
                librarySearchSupport.endSearch(gameData, begun, shuffled, playerName
                        + " searches their library but finds no " + cardLabel + "."
                        + (shuffled ? " Library is shuffled." : ""));
            }
            return;
        }
        interactionHandlerRegistry.begin(gameData, choice);
    }

    /** Where a card taken without searching a library was looked for: "outside the game or face-up in exile". */
    private static String whereNotSearched(Set<Zone> zones) {
        List<String> names = new ArrayList<>();
        if (zones.contains(Zone.GRAVEYARD)) {
            names.add("in their graveyard");
        }
        if (zones.contains(Zone.OUTSIDE_GAME)) {
            names.add("outside the game");
        }
        if (zones.contains(Zone.EXILE)) {
            names.add("face-up in exile");
        }
        return String.join(" or ", names);
    }

    private boolean matches(GameData gameData, Card card, CardPredicate filter, UUID playerId) {
        return filter == null || predicateEvaluationService.matchesCardPredicate(card, filter, null, gameData,
                playerId);
    }
}
