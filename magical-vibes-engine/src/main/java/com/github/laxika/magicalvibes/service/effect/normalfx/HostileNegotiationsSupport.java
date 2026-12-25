package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingHostileNegotiations;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Completes the two player choices that resolve Hostile Negotiations. */
@Component
@RequiredArgsConstructor
public class HostileNegotiationsSupport
        implements ChosenOpponentContinuation<ChosenOpponentFollowUp.HostileNegotiationsPiles> {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final InputCompletionService inputCompletionService;
    private final GraveyardService graveyardService;
    private final ChosenOpponentSupport chosenOpponentSupport;

    /** Turns the controller's pile face up, then the controller chooses the opponent who chooses a pile. */
    public void revealPileAndPromptOpponent(GameData gameData, boolean pile1FaceUp) {
        PendingHostileNegotiations state = gameData.peekPendingInteraction(PendingHostileNegotiations.class);
        if (state == null) {
            throw new IllegalStateException("Missing Hostile Negotiations state");
        }

        String controllerName = gameData.playerIdToName.get(state.controllerId());
        gameLogService.append(gameData, GameLog.text(controllerName + " turns "
                + (pile1FaceUp ? "Pile 1" : "Pile 2") + " face up with Hostile Negotiations."));
        chosenOpponentSupport.chooseThen(gameData, state.controllerId(), "Hostile Negotiations",
                new ChosenOpponentFollowUp.HostileNegotiationsPiles(pile1FaceUp));
    }

    @Override
    public Class<ChosenOpponentFollowUp.HostileNegotiationsPiles> followUpType() {
        return ChosenOpponentFollowUp.HostileNegotiationsPiles.class;
    }

    /**
     * "An opponent chooses one of those piles": the chosen opponent is asked. With no opponent left, nobody chooses,
     * so neither pile is put into the hand or the graveyard and the cards stay exiled.
     */
    @Override
    public void continueWithOpponent(GameData gameData, UUID opponentId,
                                     ChosenOpponentFollowUp.HostileNegotiationsPiles piles) {
        if (opponentId == null) {
            gameData.pollPendingInteraction(PendingHostileNegotiations.class);
            inputCompletionService.finish(gameData);
            return;
        }
        PendingHostileNegotiations state = gameData.peekPendingInteraction(PendingHostileNegotiations.class);
        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.YesNoPick(opponentId, GameText.plain(
                        "Choose a pile to put into the controller's hand. Yes = Pile 1 ("
                                + (piles.pile1FaceUp() ? cardNames(state.pile1Cards()) : faceDown(state.pile1Cards()))
                                + "), No = Pile 2 ("
                                + (piles.pile1FaceUp() ? faceDown(state.pile2Cards()) : cardNames(state.pile2Cards()))
                                + ")."),
                        true, new YesNoContext.PileToHand()));
    }

    /** Asks the controller, who has looked at both piles, which to turn face up. */
    void beginFaceUpChoice(GameData gameData, UUID controllerId, List<Card> pile1, List<Card> pile2) {
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.YesNoPick(controllerId, GameText.plain(
                "Choose a pile to turn face up. Yes = Pile 1 (" + cardNames(pile1) + "), No = Pile 2 ("
                        + cardNames(pile2) + ")."),
                true, new YesNoContext.TurnPileFaceUp()));
    }

    /** The names of cards the player asked may look at: the prompt goes only to them. */
    private static String cardNames(List<Card> pile) {
        return pile.isEmpty() ? "empty" : pile.stream().map(Card::getName).collect(Collectors.joining(", "));
    }

    private static String faceDown(List<Card> pile) {
        return "face down, " + pile.size() + " cards";
    }

    /** Moves the opponent's chosen pile to hand and the other pile to the graveyard. */
    public void completeOpponentChoice(GameData gameData, boolean choosePile1) {
        PendingHostileNegotiations state = gameData.pollPendingInteraction(PendingHostileNegotiations.class);
        if (state == null) {
            throw new IllegalStateException("Missing Hostile Negotiations state");
        }

        List<Card> chosenPile = choosePile1 ? state.pile1Cards() : state.pile2Cards();
        List<Card> otherPile = choosePile1 ? state.pile2Cards() : state.pile1Cards();
        UUID controllerId = state.controllerId();
        for (Card card : chosenPile) {
            if (gameData.removeFromExile(card.getId())) {
                gameData.addCardToHand(controllerId, card);
            }
        }
        gameData.rulesEvents.together(() -> {
            for (Card card : otherPile) {
                if (gameData.removeFromExile(card.getId())) {
                    graveyardService.addCardToGraveyard(gameData, controllerId, card, Zone.EXILE);
                }
            }
        });

        String controllerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.text(controllerName + " takes "
                + (choosePile1 ? "Pile 1" : "Pile 2")
                + " into their hand and puts the other pile into their graveyard."));
    }
}
