package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChosenOpponentContinuation;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChosenOpponentSupport;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Handles the controller's four-card Turtles Forever search selection. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TurtlesForeverSearchChoiceInteractionHandler
        implements InteractionHandler<PendingInteraction.TurtlesForeverSearchChoice>,
        ChosenOpponentContinuation<ChosenOpponentFollowUp.TurtlesForeverReveal> {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final InputCompletionService inputCompletionService;
    private final ChosenOpponentSupport chosenOpponentSupport;

    @Override
    public Class<PendingInteraction.TurtlesForeverSearchChoice> handledType() {
        return PendingInteraction.TurtlesForeverSearchChoice.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.CardsChosen.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player,
                             PendingInteraction.TurtlesForeverSearchChoice interaction,
                             InteractionAnswer answer) {
        if (!player.getId().equals(interaction.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }

        List<UUID> cardIds = ((InteractionAnswer.CardsChosen) answer).cardIds();
        if (cardIds == null || cardIds.size() > 4) {
            throw new IllegalStateException("Must choose at most 4 cards");
        }

        Map<UUID, Card> cardsById = new HashMap<>();
        for (Card card : interaction.pool()) {
            cardsById.put(card.getId(), card);
        }
        Set<UUID> chosenIds = new HashSet<>();
        for (UUID cardId : cardIds) {
            Card card = cardsById.get(cardId);
            if (card == null) {
                throw new IllegalStateException("Invalid card ID: " + cardId);
            }
            if (!chosenIds.add(cardId)) {
                throw new IllegalStateException("Duplicate card ID: " + cardId);
            }
            validateSourceContainsCard(gameData, interaction, cardId);
        }

        List<Card> chosen = cardIds.stream().map(cardsById::get).toList();
        if (!CardNames.differentInSearch(chosen, card -> interaction.libraryCardIds().contains(card.getId()))) {
            throw new IllegalStateException("Must choose cards with different names");
        }
        gameData.interaction.clearAwaitingInput();
        if (chosen.isEmpty()) {
            LibraryShuffleHelper.shuffleLibrary(gameData, interaction.playerId());
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(interaction.playerId()) + " finds no cards."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        List<Card> deck = gameData.playerDecks.get(interaction.playerId());
        List<Card> sideboard = com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, interaction.playerId());
        deck.removeIf(card -> chosenIds.contains(card.getId()));
        if (sideboard != null) {
            sideboard.removeIf(card -> chosenIds.contains(card.getId()));
        }

        String controllerName = gameData.playerIdToName.get(interaction.playerId());
        GameLog.Builder revealBuilder = GameLog.builder().text(controllerName + " reveals ");
        for (int i = 0; i < chosen.size(); i++) {
            if (i > 0) revealBuilder.text(", ");
            revealBuilder.card(chosen.get(i));
        }
        revealBuilder.text(".");
        gameLogService.append(gameData, revealBuilder.build());

        if (chosen.size() <= 2) {
            for (Card card : chosen) {
                gameData.addCardToHand(interaction.playerId(), card);
            }
            LibraryShuffleHelper.shuffleLibrary(gameData, interaction.playerId());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        log.info("Game {} - {} revealed four Turtles Forever cards; opponent chooses two",
                gameData.id, controllerName);
        chosenOpponentSupport.chooseThen(gameData, interaction.playerId(), "Turtles Forever",
                new ChosenOpponentFollowUp.TurtlesForeverReveal(interaction.playerId(), chosen));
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
        if (opponentId == null) {
            gameData.playerDecks.get(reveal.controllerId()).addAll(reveal.revealedCards());
            LibraryShuffleHelper.shuffleLibrary(gameData, reveal.controllerId());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.TurtlesForeverOpponentChoice(
                        opponentId, reveal.controllerId(), new ArrayList<>(reveal.revealedCards())));
    }

    private void validateSourceContainsCard(GameData gameData,
                                            PendingInteraction.TurtlesForeverSearchChoice interaction,
                                            UUID cardId) {
        boolean librarySource = interaction.libraryCardIds().contains(cardId);
        boolean outsideGameSource = interaction.outsideGameCardIds().contains(cardId);
        if (librarySource == outsideGameSource) {
            throw new IllegalStateException("Invalid Turtles Forever card source: " + cardId);
        }
        List<Card> source = librarySource
                ? gameData.playerDecks.get(interaction.playerId())
                : com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, interaction.playerId());
        if (source == null || source.stream().noneMatch(card -> card.getId().equals(cardId))) {
            throw new IllegalStateException("Card is no longer available: " + cardId);
        }
    }
}
