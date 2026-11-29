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
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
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
 * Resolves {@link DiscardAnyNumberEffect}: the discarding player (the effect's player subject) chooses how many of their
 * matching hand cards to discard (an {@code XValueChoice}, answered by resolving this effect again before anything
 * changes), then which ones, or they are discarded at random. It is a {@link StepKind#DISCARD} step, opened as each run
 * begins; each card discarded adds to it, those of the discard prompt as it is answered. A player another player's
 * effect can't make discard ({@code isDiscardPrevented}) isn't asked and discards nothing.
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
    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DiscardAnyNumberEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var discardAnyNumber = (DiscardAnyNumberEffect) effect;
        entry.recordStep(StepKind.DISCARD, StepOutcome.NONE);
        List<UUID> players = subjectResolutionService.players(gameData, entry, discardAnyNumber,
                discardAnyNumber.player());
        if (players.isEmpty()) {
            gameData.chosenXValue = null;
            entry.setEventValue(0);
            return;
        }
        UUID playerId = players.getFirst();
        String playerName = gameData.playerIdToName.get(playerId);
        String cardName = entry.getCard().getName();
        String cards = discardAnyNumber.cardDescription();
        boolean causedByOpponent = !playerId.equals(entry.getControllerId());
        List<Integer> validIndices = matchingHandIndices(gameData, playerId, discardAnyNumber,
                entry.getCard().getId());
        int max = discardAnyNumber.anyNumber() ? DiscardAnyNumberEffect.ANY_NUMBER
                : Math.max(0, amountEvaluationService.evaluate(gameData, discardAnyNumber.max(),
                AmountContext.forStackEntry(entry, null)));

        if (gameData.chosenXValue != null) {
            int chosenCount = Math.min(gameData.chosenXValue, Math.min(max, validIndices.size()));
            gameData.chosenXValue = null;
            entry.setEventValue(chosenCount);

            if (chosenCount == 0) {
                gameLogService.append(gameData,
                        GameLog.text(playerName + " chooses to discard 0 " + cards + " for " + cardName + "."));
                return;
            }

            gameData.discardCausedByOpponent = causedByOpponent;
            if (discardAnyNumber.random()) {
                playerInteractionSupport.resolveRandomDiscardCards(gameData, playerId, cardName, chosenCount);
            } else if (discardAnyNumber.filter() == null) {
                playerInteractionSupport.resolveDiscardCards(gameData, playerId, chosenCount);
            } else {
                playerInputService.beginDiscardChoice(gameData, playerId, validIndices,
                        cardName + " — Choose " + cards + " to discard.", chosenCount);
            }
            return;
        }

        entry.setEventValue(0);
        if (causedByOpponent && gameQueryService.isDiscardPrevented(gameData, playerId)) {
            gameLogService.append(gameData, GameLog.text(playerName + " can't be made to discard cards."));
            return;
        }
        if (validIndices.isEmpty() || max == 0) {
            gameLogService.append(gameData,
                    GameLog.text(playerName + " has no " + cards + " to discard for " + cardName + "."));
            log.info("Game {} - {} has no {} to discard for {}", gameData.id, playerName, cards, cardName);
            return;
        }

        int most = Math.min(max, validIndices.size());
        String prompt = discardAnyNumber.anyNumber()
                ? "Discard any number of " + cards + " for " + cardName + "."
                : "Discard up to " + max + " " + cards + " for " + cardName + ".";
        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.XValueChoice(playerId, most, prompt, cardName));
    }

    private List<Integer> matchingHandIndices(GameData gameData, UUID playerId, DiscardAnyNumberEffect effect,
                                              UUID sourceCardId) {
        List<Card> hand = gameData.playerHands.get(playerId);
        List<Integer> validIndices = new ArrayList<>();
        if (hand == null) {
            return validIndices;
        }
        for (int i = 0; i < hand.size(); i++) {
            if (effect.filter() == null
                    || predicateEvaluationService.matchesCardPredicate(hand.get(i), effect.filter(), sourceCardId, gameData)) {
                validIndices.add(i);
            }
        }
        return validIndices;
    }
}
