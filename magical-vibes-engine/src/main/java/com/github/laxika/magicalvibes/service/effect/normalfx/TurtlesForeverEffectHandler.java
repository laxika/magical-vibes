package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.TurtlesForeverEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Resolves Turtles Forever's four-card library and outside-the-game search. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TurtlesForeverEffectHandler implements NormalEffectHandlerBean {

    private static final int SEARCH_COUNT = 4;

    private final GameLogService gameLogService;
    private final LibrarySearchSupport librarySearchSupport;
    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TurtlesForeverEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        // A prevented library search leaves only the cards outside the game; the shuffle is part of putting the rest
        // into the library.
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, false);
        List<Card> searchableLibrary = begun == null ? List.of() : begun.searchableCards(gameData);

        CardPredicate filter = new CardAllOfPredicate(List.of(
                new CardSupertypePredicate(CardSupertype.LEGENDARY),
                new CardTypePredicate(CardType.CREATURE)));
        // A card with all card names can be found in a library in place of any card searched for (MB2 504 ruling).
        List<Card> libraryCandidates = searchableLibrary.stream()
                .filter(card -> card.hasAllCardNames() || predicateEvaluationService.matchesCardPredicate(
                        card, filter, null, gameData, controllerId))
                .toList();
        List<Card> outsideGameCandidates = com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, controllerId).stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, filter, null, gameData, controllerId))
                .toList();
        List<Card> pool = new ArrayList<>(libraryCandidates);
        pool.addAll(outsideGameCandidates);

        if (CardNames.mostDifferentInSearch(pool, libraryCandidates::contains) < SEARCH_COUNT) {
            String message = gameData.playerIdToName.get(controllerId)
                    + " cannot find four legendary creature cards with different names.";
            if (begun != null) {
                librarySearchSupport.endSearch(gameData, begun, true, message);
            } else {
                gameLogService.append(gameData, GameLog.text(message));
            }
            return;
        }

        if (ChoosePlayerEffectHandler.onlyOpponent(gameData, controllerId) == null) {
            return;
        }

        interactionHandlerRegistry.begin(gameData, new PendingInteraction.TurtlesForeverSearchChoice(
                controllerId,
                pool,
                libraryCandidates.stream().map(Card::getId).toList(),
                outsideGameCandidates.stream().map(Card::getId).toList()));
        log.info("Game {} - {} searches library and outside the game for Turtles Forever",
                gameData.id, gameData.playerIdToName.get(controllerId));
    }
}
