package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.TurtlesForeverEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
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
public class TurtlesForeverEffectHandler implements ChosenCardsEffectHandlerBean,
        ChosenOpponentContinuation<ChosenOpponentFollowUp.TurtlesForeverReveal> {

    private static final int SEARCH_COUNT = 4;
    private static final int OPPONENT_COUNT = 2;

    private final GameLogService gameLogService;
    private final LibrarySearchSupport librarySearchSupport;
    private final OppositionAgentSupport oppositionAgentSupport;
    private final ChosenOpponentSupport chosenOpponentSupport;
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
        List<Card> outsideGameCandidates = OutsideGameCards.view(gameData, controllerId).stream()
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

        // Cards of a stated quality in a library needn't be found (CR 701.23b).
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(SEARCH_COUNT,
                oppositionAgentSupport.finderOf(gameData, begun, controllerId), pool,
                GameText.plain("Choose up to four legendary creature cards with different names from your library "
                        + "and outside the game to reveal."),
                new CardChoiceContext.ForEffect(effect)));
        log.info("Game {} - {} searches library and outside the game for Turtles Forever",
                gameData.id, gameData.playerIdToName.get(controllerId));
    }

    @Override
    public void validate(GameData gameData, StackEntry entry, CardEffect effect, List<Card> cards) {
        List<Card> library = gameData.playerDecks.get(entry.getControllerId());
        if (!CardNames.differentInSearch(cards, library::contains)) {
            throw new IllegalStateException("Must choose cards with different names");
        }
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        UUID controllerId = entry.getControllerId();
        String controllerName = gameData.playerIdToName.get(controllerId);
        if (cards.isEmpty()) {
            LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
            gameLogService.append(gameData, GameLog.text(controllerName + " finds no cards."));
            return Epilogue.FINISH;
        }
        List<Card> library = gameData.playerDecks.get(controllerId);
        library.removeAll(cards);
        OutsideGameCards.view(gameData, controllerId).removeIf(cards::contains);
        if (oppositionAgentSupport.exilesFound(gameData, controllerId, player.getId(), cards)) {
            LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
            return Epilogue.FINISH;
        }

        GameLog.Builder reveal = GameLog.builder().text(controllerName + " reveals ");
        for (int i = 0; i < cards.size(); i++) {
            reveal.text(i > 0 ? ", " : "").card(cards.get(i));
        }
        gameLogService.append(gameData, reveal.text(".").build());

        if (cards.size() <= OPPONENT_COUNT) {
            cards.forEach(card -> gameData.addCardToHand(controllerId, card));
            LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
            return Epilogue.FINISH;
        }
        chosenOpponentSupport.chooseThen(gameData, controllerId, "Turtles Forever",
                new ChosenOpponentFollowUp.TurtlesForeverReveal(controllerId, cards));
        return gameData.interaction.isAwaitingInput() ? Epilogue.NEXT_PROMPT : Epilogue.FINISH;
    }

    @Override
    public Class<ChosenOpponentFollowUp.TurtlesForeverReveal> followUpType() {
        return ChosenOpponentFollowUp.TurtlesForeverReveal.class;
    }

    /**
     * "An opponent chooses two of them": the chosen opponent chooses them. With no opponent left nothing is chosen,
     * so every revealed card is shuffled into the library.
     */
    @Override
    public void continueWithOpponent(GameData gameData, UUID opponentId,
                                     ChosenOpponentFollowUp.TurtlesForeverReveal reveal) {
        UUID controllerId = reveal.controllerId();
        if (opponentId == null) {
            gameData.playerDecks.get(controllerId).addAll(reveal.revealedCards());
            LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
            return;
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.CardPick(opponentId, reveal.revealedCards(),
                SelectionCount.exactly(OPPONENT_COUNT),
                GameText.plain("Choose two cards to put into " + gameData.playerIdToName.get(controllerId)
                        + "'s hand. Shuffle the rest into their library."),
                new CardChoiceContext.HandRestIntoLibrary(controllerId, reveal.revealedCards())));
    }

    @Override
    public Epilogue epilogue() {
        return Epilogue.NEXT_PROMPT;
    }
}
