package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPileDisposition;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingPileSeparation;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardsAndSeparateEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link RevealTopCardsAndSeparateEffect}: takes the top {@code count} cards of the
 * controller's library, then hands the pile split to the appropriate player. Reuses the shared card-pile
 * separation flow ({@link PendingPileSeparation} with {@link CardPileDisposition#HAND}); the
 * pile separator and chooser depend on the effect variant, while the chosen pile goes to hand
 * and the other to the graveyard. (Unesh, Criosphinx Sovereign; Steam Augury; Fortune's Favor.)
 * A disposition whose piles are both face down ({@link CardPileDisposition#bothPilesFaceDown()}) has the
 * separating player only look at the cards (Phyrexian Portal).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RevealTopCardsAndSeparateEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final PlayerInputService playerInputService;
    private final GraveyardReturnSupport graveyardReturnSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RevealTopCardsAndSeparateEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (RevealTopCardsAndSeparateEffect) effect;

        UUID controllerId = entry.getControllerId();
        String playerName = gameData.playerIdToName.get(controllerId);
        List<Card> deck = gameData.playerDecks.get(controllerId);
        int count = Math.max(0, amountEvaluationService.evaluate(
                gameData, e.count(), AmountContext.forStackEntry(entry, null)));

        List<Card> revealedCards = new ArrayList<>();
        Map<UUID, UUID> cardOwners = new HashMap<>();
        for (int i = 0; i < count && deck != null && !deck.isEmpty(); i++) {
            Card card = deck.removeFirst();
            revealedCards.add(card);
            cardOwners.put(card.getId(), controllerId);
        }

        if (revealedCards.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(playerName + "'s library is empty."));
            if (e.disposition() == CardPileDisposition.HAND_AND_THOPTER) {
                graveyardReturnSupport.createIntrudeThopter(gameData, entry, 0);
            }
            return;
        }

        boolean bothPilesFaceDown = e.disposition().bothPilesFaceDown();
        if (bothPilesFaceDown && e.targetedSeparator() && entry.getTargetId() != null) {
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(entry.getTargetId())
                    + " looks at the top " + revealedCards.size() + " cards of " + playerName + "'s library."));
        } else if (e.faceDownPile() || bothPilesFaceDown) {
            gameLogService.append(gameData, GameLog.text(playerName + " looks at the top "
                    + revealedCards.size() + " cards of their library."));
        } else {
            String revealedNames = revealedCards.stream().map(Card::getName).collect(Collectors.joining(", "));
            gameLogService.append(gameData, GameLog.text(playerName + " reveals " + revealedNames + "."));
        }

        List<UUID> opponentIds = gameData.orderedPlayerIds.stream()
                .filter(id -> !id.equals(controllerId))
                .toList();
        boolean controllerPicksSeparatingOpponent = !e.defendingPlayerChoosesPile() && !e.targetedSeparator()
                && opponentIds.size() > 1;
        UUID opponentId = e.defendingPlayerChoosesPile()
                ? defendingPlayerId(gameData, entry)
                : e.targetedSeparator()
                        ? entry.getTargetId()
                        : opponentIds.size() == 1 || e.controllerSeparates() && e.faceDownPile() && !opponentIds.isEmpty()
                                || controllerPicksSeparatingOpponent
                                ? opponentIds.getFirst() : null;
        if (opponentId == null || opponentId.equals(controllerId) || !gameData.playerIds.contains(opponentId)) {
            // No opponent to separate the piles — put the revealed cards into the controller's hand.
            for (Card card : revealedCards) {
                gameData.addCardToHand(controllerId, card);
            }
            if (e.disposition() == CardPileDisposition.HAND_AND_THOPTER) {
                graveyardReturnSupport.createIntrudeThopter(gameData, entry, 0);
            }
            return;
        }

        gameData.recordPileGroupingOrGuess(entry);
        gameData.queueInteraction(new PendingPileSeparation(controllerId, opponentId,
                List.of(), revealedCards, cardOwners, List.of(), List.of(), e.disposition(),
                !e.controllerSeparates()));

        if (controllerPicksSeparatingOpponent) {
            gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.CuratorOpponentChoice());
            playerInputService.beginAnyTargetChoice(gameData, controllerId, List.of(), opponentIds,
                    e.controllerSeparates()
                            ? "Choose an opponent to choose a pile for " + entry.getCard().getName() + "."
                            : "Choose an opponent to separate the cards for " + entry.getCard().getName() + ".");
            return;
        }

        UUID separatorId = e.controllerSeparates() ? controllerId : opponentId;
        String prompt;
        if (bothPilesFaceDown) {
            prompt = "Look at the top " + revealedCards.size() + " cards of " + playerName + "'s library and "
                    + "separate them into two face-down piles. Select cards for Pile 1 (unselected cards form Pile 2).";
        } else if (e.faceDownPile()) {
            prompt = e.controllerSeparates()
                    ? "Look at the cards and select cards for the face-up pile (unselected cards form the face-down pile)."
                    : "Separate the cards into a face-down pile and a face-up pile. Select cards for the face-down pile (unselected form the face-up pile).";
        } else {
            prompt = "Separate the revealed cards into two piles. Select cards for Pile 1 (unselected form Pile 2).";
        }
        playerInputService.beginMultiGraveyardChoice(gameData, separatorId, revealedCards, revealedCards.size(), prompt);
    }

    private UUID defendingPlayerId(GameData gameData, StackEntry entry) {
        UUID attackedTargetId = entry.getAttackedTargetId();
        if (attackedTargetId == null) {
            return null;
        }
        return gameData.playerIds.contains(attackedTargetId)
                ? attackedTargetId
                : gameQueryService.findPermanentController(gameData, attackedTargetId);
    }
}
