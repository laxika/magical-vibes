package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link DiscardAnyNumberEffect}: the controller chooses how many of their matching hand cards to discard
 * (an {@code XValueChoice}, answered by resolving this effect again before anything changes), then which ones, or they
 * are discarded at random. It is a {@link StepKind#DISCARD} step, opened as each run begins; each card discarded adds
 * to it, those of the discard prompt as it is answered.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DiscardAnyNumberEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PlayerInteractionSupport playerInteractionSupport;
    private final PlayerInputService playerInputService;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DiscardAnyNumberEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var discardAnyNumber = (DiscardAnyNumberEffect) effect;
        UUID controllerId = entry.getControllerId();
        String playerName = gameData.playerIdToName.get(controllerId);
        String cardName = entry.getCard().getName();
        String cards = discardAnyNumber.cardDescription();
        entry.recordStep(StepKind.DISCARD, StepOutcome.NONE);
        List<Integer> validIndices = matchingHandIndices(gameData, controllerId, discardAnyNumber,
                entry.getCard().getId());

        if (gameData.chosenXValue != null) {
            int chosenCount = Math.min(gameData.chosenXValue, Math.min(discardAnyNumber.max(), validIndices.size()));
            gameData.chosenXValue = null;
            entry.setEventValue(chosenCount);

            if (chosenCount == 0) {
                gameLogService.append(gameData,
                        GameLog.text(playerName + " chooses to discard 0 " + cards + " for " + cardName + "."));
                return;
            }

            gameData.discardCausedByOpponent = false;
            if (discardAnyNumber.random()) {
                playerInteractionSupport.resolveRandomDiscardCards(gameData, controllerId, cardName, chosenCount);
            } else if (discardAnyNumber.filter() == null) {
                playerInteractionSupport.resolveDiscardCards(gameData, controllerId, chosenCount);
            } else {
                playerInputService.beginDiscardChoice(gameData, controllerId, validIndices,
                        cardName + " — Choose " + cards + " to discard.", chosenCount);
            }
            return;
        }

        entry.setEventValue(0);
        if (validIndices.isEmpty()) {
            gameLogService.append(gameData,
                    GameLog.text(playerName + " has no " + cards + " to discard for " + cardName + "."));
            log.info("Game {} - {} has no {} to discard for {}", gameData.id, playerName, cards, cardName);
            return;
        }

        int most = Math.min(discardAnyNumber.max(), validIndices.size());
        String prompt = discardAnyNumber.max() == DiscardAnyNumberEffect.ANY_NUMBER
                ? "Discard any number of " + cards + " for " + cardName + "."
                : "Discard up to " + discardAnyNumber.max() + " " + cards + " for " + cardName + ".";
        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.XValueChoice(controllerId, most, prompt, cardName));
    }

    private List<Integer> matchingHandIndices(GameData gameData, UUID controllerId, DiscardAnyNumberEffect effect,
                                              UUID sourceCardId) {
        List<Card> hand = gameData.playerHands.get(controllerId);
        List<Integer> validIndices = new ArrayList<>();
        if (hand == null) {
            return validIndices;
        }
        for (int i = 0; i < hand.size(); i++) {
            if (effect.filter() == null
                    || predicateEvaluationService.matchesCardPredicate(hand.get(i), effect.filter(), sourceCardId)) {
                validIndices.add(i);
            }
        }
        return validIndices;
    }
}
