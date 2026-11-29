package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryForUpToTwoBasicLandsSharingTypeEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Searches for up to two basic land cards that share a land type. Both cards are chosen before either
 * is put onto the battlefield, so they enter simultaneously: the second pick is narrowed by the land
 * types of the first through {@link LibrarySearchParams#requireSharedLandType()}.
 */
@Component
@RequiredArgsConstructor
public class SearchLibraryForUpToTwoBasicLandsSharingTypeEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final LibrarySearchSupport librarySearchSupport;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SearchLibraryForUpToTwoBasicLandsSharingTypeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        if (controllerId == null) {
            return;
        }
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) {
            return;
        }

        String playerName = gameData.playerIdToName.get(controllerId);
        CardPredicate basicLand = CardPredicateUtils.basicLand();

        List<Card> matchingCards = begun.searchableCards(gameData).stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, basicLand, null, gameData, controllerId))
                .filter(card -> !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, Zone.LIBRARY))
                .toList();

        if (matchingCards.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, playerName
                    + " searches their library but finds no basic land cards. Library is shuffled.");
            return;
        }

        String prompt = "Search your library for up to two basic land cards that share a land type, "
                + "put them onto the battlefield tapped, then shuffle.";
        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun,
                LibrarySearchParams.builder(controllerId, new ArrayList<>(matchingCards))
                        .remainingCount(2)
                        .canFailToFind(true)
                        .filterPredicate(basicLand)
                        .destination(LibrarySearchDestination.BATTLEFIELD_TAPPED)
                        .requireSharedLandType(true)
                        .prompt(prompt)
                        .build(),
                prompt, true);
    }
}
