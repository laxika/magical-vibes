package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.VerdantMasteryEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.choice.DistributeFoundLandsContinuation;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class VerdantMasteryEffectHandler implements ChosenCardsEffectHandlerBean,
        ChosenOpponentContinuation<ChosenOpponentFollowUp.VerdantMasteryReveal> {

    private static final int SEARCH_COUNT = 4;

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final LibrarySearchSupport librarySearchSupport;
    private final OppositionAgentSupport oppositionAgentSupport;
    private final ChosenOpponentSupport chosenOpponentSupport;
    private final DistributeFoundLandsContinuation distribution;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return VerdantMasteryEffect.class;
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

        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, gameData.playerIdToName.get(controllerId)
                    + " searches their library but it is empty. Library is shuffled.");
            return;
        }

        List<Card> searchableCards = begun.searchableCards(gameData).stream()
                .filter(card -> isBasicLand(card, gameData, controllerId))
                .toList();
        if (searchableCards.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, gameData.playerIdToName.get(controllerId)
                    + " searches their library but finds no basic land cards. Library is shuffled.");
            return;
        }

        // Cards of a stated quality needn't be found (CR 701.23b).
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(
                Math.min(SEARCH_COUNT, searchableCards.size()),
                oppositionAgentSupport.finderOf(gameData, begun, controllerId), searchableCards,
                GameText.plain("Choose up to four basic land cards to reveal for Verdant Mastery."),
                new CardChoiceContext.ForEffect(effect)));
        gameLogService.append(gameData, GameLog.text(
                gameData.playerIdToName.get(controllerId)
                        + " searches their library for up to four basic land cards."));
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        UUID controllerId = entry.getControllerId();
        String controllerName = gameData.playerIdToName.get(controllerId);
        if (cards.isEmpty()) {
            LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
            gameLogService.append(gameData, GameLog.text(controllerName
                    + " finds no basic land cards with Verdant Mastery. Library is shuffled."));
            return Epilogue.FINISH;
        }
        if (oppositionAgentSupport.exilesFound(gameData, controllerId, player.getId(), cards)) {
            LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
            return Epilogue.FINISH;
        }
        gameData.playerDecks.get(controllerId).removeAll(cards);
        gameLogService.append(gameData, GameLog.text(controllerName + " reveals "
                + cards.stream().map(Card::getName).collect(Collectors.joining(", ")) + " with Verdant Mastery."));
        if (!((VerdantMasteryEffect) effect).alternateCost()) {
            return distribution.distribute(gameData, controllerId, null, cards);
        }
        chosenOpponentSupport.chooseThen(gameData, controllerId, "Verdant Mastery",
                new ChosenOpponentFollowUp.VerdantMasteryReveal(controllerId, cards));
        return gameData.interaction.isAwaitingInput() ? Epilogue.NEXT_PROMPT : Epilogue.FINISH;
    }

    @Override
    public Class<ChosenOpponentFollowUp.VerdantMasteryReveal> followUpType() {
        return ChosenOpponentFollowUp.VerdantMasteryReveal.class;
    }

    /** "Put one of them onto the battlefield tapped under an opponent's control": that opponent is chosen. */
    @Override
    public void continueWithOpponent(GameData gameData, UUID opponentId,
                                     ChosenOpponentFollowUp.VerdantMasteryReveal reveal) {
        distribution.distribute(gameData, reveal.controllerId(), opponentId, reveal.revealedLands());
    }

    @Override
    public Epilogue epilogue() {
        return Epilogue.NEXT_PROMPT;
    }

    private boolean isBasicLand(Card card, GameData gameData, UUID cardOwnerId) {
        return card.hasType(CardType.LAND)
                && gameQueryService.cardHasSupertype(card, CardSupertype.BASIC, gameData, cardOwnerId);
    }
}
