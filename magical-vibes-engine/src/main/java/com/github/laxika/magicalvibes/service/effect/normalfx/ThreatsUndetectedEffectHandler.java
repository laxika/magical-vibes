package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingPileSeparation;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ThreatsUndetectedEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Resolves Threats Undetected's different-power creature search and opponent choice. The search is recorded whatever it
 * finds, and a prevented search still shuffles.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ThreatsUndetectedEffectHandler implements NormalEffectHandlerBean {

    private final LibrarySearchSupport librarySearchSupport;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ThreatsUndetectedEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        if (ChoosePlayerEffectHandler.onlyOpponent(gameData, controllerId) == null) {
            return;
        }
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) {
            return;
        }

        CardTypePredicate creaturePredicate = new CardTypePredicate(CardType.CREATURE);
        String playerName = gameData.playerIdToName.get(controllerId);
        List<Card> matchingCards = begun.searchableCards(gameData).stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, creaturePredicate, null, gameData, controllerId))
                .toList();
        if (matchingCards.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, playerName + " searches their library but finds no "
                    + CardPredicateUtils.describeFilter(creaturePredicate) + ". Library is shuffled.");
            return;
        }

        // The opponent who chooses is chosen once the cards are revealed (LibraryChoiceHandlerService).
        gameData.queueInteraction(new PendingPileSeparation(controllerId, null,
                List.of(), Map.of(), List.of(), List.of(),
                com.github.laxika.magicalvibes.model.CardPileDisposition.THREATS_UNDETECTED));

        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun,
                LibrarySearchParams.builder(controllerId, new ArrayList<>(matchingCards))
                        .remainingCount(4)
                        .reveals(true)
                        .canFailToFind(true)
                        .destination(LibrarySearchDestination.THREATS_UNDETECTED_POOL)
                        .limits(SearchLimits.matching(creaturePredicate)
                                .together(SearchLimits.Together.DIFFERENT_POWERS))
                        .build(),
                "Search your library for a creature card with a different power to reveal (4 remaining).",
                true);

        log.info("Game {} - {} begins a Threats Undetected library search", gameData.id, playerName);
    }
}
