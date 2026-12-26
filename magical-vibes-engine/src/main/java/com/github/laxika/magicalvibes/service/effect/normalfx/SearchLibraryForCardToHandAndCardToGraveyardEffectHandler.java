package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp.CardToGraveyardPick;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryForCardToHandAndCardToGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves "search your library for a card, put it into your hand and another into your graveyard, then shuffle"
 * (Jarad's Orders, Final Parting): one search for both cards, recorded whatever it finds. The graveyard pick stays
 * within the cards the search could find as it began. A prevented search still shuffles.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SearchLibraryForCardToHandAndCardToGraveyardEffectHandler implements NormalEffectHandlerBean {

    private final LibrarySearchSupport librarySearchSupport;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SearchLibraryForCardToHandAndCardToGraveyardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        doResolve(gameData, entry, (SearchLibraryForCardToHandAndCardToGraveyardEffect) effect);
    }

    private void doResolve(GameData gameData, StackEntry entry,
                           SearchLibraryForCardToHandAndCardToGraveyardEffect effect) {
        UUID controllerId = entry.getControllerId();
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) return;

        List<Card> deck = gameData.playerDecks.get(controllerId);
        String playerName = gameData.playerIdToName.get(controllerId);

        if (deck == null || deck.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true,
                    playerName + " searches their library but it is empty. Library is shuffled.");
            return;
        }

        CardPredicate filter = effect.filter();
        List<Card> searchable = begun.searchableCards(gameData);
        List<Card> candidates = filter == null
                ? new ArrayList<>(searchable)
                : searchable.stream()
                        .filter(c -> predicateEvaluationService.matchesCardPredicate(c, filter, null, gameData, controllerId))
                        .toList();

        if (candidates.isEmpty()) {
            String noMatch = filter == null ? "cards" : "matching cards";
            librarySearchSupport.endSearch(gameData, begun, true,
                    playerName + " searches their library but finds no " + noMatch + ". Library is shuffled.");
            return;
        }

        String prompt = filter == null
                ? "Search your library for a card to put into your hand."
                : "Search your library for a " + CardPredicateUtils.describeFilter(filter)
                        + " to put into your hand.";
        CardToGraveyardPick graveyardPick = new CardToGraveyardPick(filter, effect.canFailToFind(), effect.reveals())
                .withinSingleSearch(begun.searchableCardIds(gameData));

        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun,
                LibrarySearchParams.builder(controllerId, candidates)
                        .reveals(effect.reveals())
                        .canFailToFind(effect.canFailToFind())
                        .destination(LibrarySearchDestination.HAND)
                        .shuffleAfterSelection(false)
                        .limits(SearchLimits.matching(filter))
                        .followUp(LibrarySearchFollowUp.forCardToGraveyard(graveyardPick))
                        .build(),
                prompt, effect.canFailToFind());

        log.info("Game {} - {} searches library for card to hand then graveyard ({} candidates)",
                gameData.id, playerName, candidates.size());
    }
}
