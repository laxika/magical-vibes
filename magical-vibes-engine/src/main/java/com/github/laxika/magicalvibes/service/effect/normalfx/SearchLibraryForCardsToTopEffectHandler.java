package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryForCardsToTopEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import java.util.List;
import java.util.UUID;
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
public class SearchLibraryForCardsToTopEffectHandler implements ChosenCardsEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final LibrarySearchSupport librarySearchSupport;
    private final OppositionAgentSupport oppositionAgentSupport;
    private final PutOnLibraryTopSupport putOnLibraryTopSupport;
    private final GameLogService gameLogService;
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

        interactionHandlerRegistry.begin(gameData, new PendingInteraction.CardPick(
                oppositionAgentSupport.finderOf(gameData, begun, controllerId), matching,
                selectionCount(searchEffect, requiredCount, matching.size()),
                prompt(searchEffect, requiredCount, matching.size(), label),
                new CardChoiceContext.ForEffect(effect)));
        log.info("Game {} - {} searches library for {} cards to put on top ({} matches)",
                gameData.id, playerName, label, matching.size());
    }

    /**
     * How many of the {@code matches} the search has to find: as many as asked for when it states a mere quantity (CR
     * 701.23d), but any smaller number, none included, of cards with a stated quality (CR 701.23b).
     */
    private static SelectionCount selectionCount(SearchLibraryForCardsToTopEffect search, int requiredCount,
                                                 int matches) {
        int max = Math.min(requiredCount < 0 ? search.maxCount() : requiredCount, matches);
        return requiredCount >= 0 && search.filter() == null
                ? SelectionCount.exactly(max) : SelectionCount.upTo(max);
    }

    private static GameText prompt(SearchLibraryForCardsToTopEffect search, int requiredCount, int matches,
                                   String label) {
        int max = requiredCount < 0 ? search.maxCount() : requiredCount;
        String number = requiredCount >= 0 && search.filter() == null
                ? String.valueOf(Math.min(max, matches))
                : max == Integer.MAX_VALUE ? "any number of" : "up to " + max;
        String cards = (search.filter() == null ? "" : label + " ") + (number.equals("1") ? "card" : "cards");
        return GameText.plain("Choose " + number + " " + cards + " to " + (search.revealCards() ? "reveal and " : "")
                + "put on top of your library.");
    }

    /** The library is shuffled before the found cards go on top of it. */
    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        UUID controllerId = entry.getControllerId();
        String playerName = gameData.playerIdToName.get(controllerId);
        if (oppositionAgentSupport.exilesFound(gameData, controllerId, player.getId(), cards)) {
            LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
            gameLogService.append(gameData, GameLog.text(playerName + " shuffles their library."));
            return Epilogue.FINISH;
        }
        gameData.playerDecks.get(controllerId).removeAll(cards);
        LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
        boolean revealed = ((SearchLibraryForCardsToTopEffect) effect).revealCards();
        if (revealed && !cards.isEmpty()) {
            GameLog.Builder reveal = GameLog.builder().text(playerName + " reveals ");
            for (int i = 0; i < cards.size(); i++) {
                reveal.text(i > 0 ? ", " : "").card(cards.get(i));
            }
            gameLogService.append(gameData, reveal.text(" and shuffles their library.").build());
        } else {
            gameLogService.append(gameData, GameLog.text(playerName + " shuffles their library."));
        }
        return putOnLibraryTopSupport.putOnTop(gameData, controllerId, cards, revealed);
    }
}
