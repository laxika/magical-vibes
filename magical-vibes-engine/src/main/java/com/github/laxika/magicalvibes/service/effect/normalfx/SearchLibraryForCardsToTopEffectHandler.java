package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryForCardsToTopEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link SearchLibraryForCardsToTopEffect} by reusing the multi-card search-to-top choice
 * used by Goblin Recruiter.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SearchLibraryForCardsToTopEffectHandler implements NormalEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final LibrarySearchSupport librarySearchSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SearchLibraryForCardsToTopEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        // Searching is recorded whatever it finds, an empty library included (CR 701.23a).
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) {
            return;
        }

        SearchLibraryForCardsToTopEffect searchEffect = (SearchLibraryForCardsToTopEffect) effect;
        CardPredicate filter = searchEffect.filter();
        DynamicAmount count = searchEffect.count();
        int requiredCount = count == null
                ? -1
                : Math.max(0, amountEvaluationService.evaluate(
                        gameData, count, AmountContext.forStackEntry(entry, null)));
        int maxCount = searchEffect.maxCount();
        String description = CardPredicateUtils.describeFilter(filter);
        String label = description.replaceFirst("\\s+card$", "");
        String playerName = gameData.playerIdToName.get(controllerId);

        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true,
                    playerName + " searches their library but it is empty. Library is shuffled.");
            return;
        }

        if (requiredCount == 0) {
            librarySearchSupport.endSearch(gameData, begun, true,
                    playerName + " searches their library. Library is shuffled.");
            return;
        }

        List<Card> matching = begun.searchableCards(gameData).stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(card, filter, null, gameData, controllerId))
                .toList();

        if (matching.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, playerName + " searches their library but finds no "
                    + label + " cards. Library is shuffled.");
            log.info("Game {} - {} searches library, no {} cards found", gameData.id, playerName, label);
            return;
        }

        List<Card> pool = new ArrayList<>(matching);
        Set<UUID> poolIds = pool.stream().map(Card::getId).collect(Collectors.toSet());
        deck.removeIf(card -> poolIds.contains(card.getId()));

        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.SearchLibraryToTopChoice(
                        controllerId, pool, label, requiredCount,
                        Math.min(maxCount, pool.size()), searchEffect.revealCards()));

        log.info("Game {} - {} searches library for {} cards to put on top ({} matches)",
                gameData.id, playerName, label, pool.size());
    }
}
