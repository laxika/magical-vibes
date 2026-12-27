package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.service.ActingSeat;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.ai.interaction.ChosenCardUse;
import com.github.laxika.magicalvibes.ai.interaction.AiInteractionContext;
import com.github.laxika.magicalvibes.ai.interaction.AiInteractionStrategies;
import com.github.laxika.magicalvibes.ai.interaction.AiInteractionStrategy;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.networking.message.BottomCardsRequest;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Handles all interactive choice prompts for AI: card selection, permanent
 * selection, color choice, mulligan bottoming, combat damage assignment, etc.
 */
@Slf4j
class AiChoiceHandler {

    private final UUID gameId;
    private final UUID aiPlayerId;
    private final GameQueryService gameQueryService;
    private final AiGameActions gameActions;

    AiChoiceHandler(UUID gameId, UUID aiPlayerId, GameQueryService gameQueryService, AiGameActions gameActions) {
        this.gameId = gameId;
        this.aiPlayerId = aiPlayerId;
        this.gameQueryService = gameQueryService;
        this.gameActions = gameActions;
    }

    // ===== Card Choice (discard) =====

    /**
     * Answers a choice of a card in hand, for an effect's discard: the card of highest mana value. A discard a cast's
     * cost asks for never reaches here; the decision engine's cost planner answers it first
     * ({@code AiDecisionEngine#answerCastCost}).
     */
    void handleCardChoice(GameData gameData) {
        if (!(gameData.interaction.activeInteraction() instanceof PendingInteraction.HandChoice cardChoice)) {
            return;
        }
        UUID choicePlayerId = cardChoice.playerId();
        List<Integer> validIndices = cardChoice.validIndices();

        if (!AiUtils.isRespondingFor(gameData, aiPlayerId, choicePlayerId)) {
            return;
        }

        List<Card> hand = gameData.playerHands.get(choicePlayerId);
        if (hand == null || validIndices == null || validIndices.isEmpty()) {
            return;
        }

        // The highest mana value, but the lowest where a card choice step gives the chosen card up
        Comparator<Integer> byManaValue = Comparator.comparingInt(i -> gameData.manaValueOf(hand.get(i)));
        int bestIndex = (ChosenCardUse.isCardChoiceStep(cardChoice) && !ChosenCardUse.wantsBestCard(gameData, cardChoice)
                ? validIndices.stream().min(byManaValue) : validIndices.stream().max(byManaValue))
                .orElse(validIndices.iterator().next());

        log.info("AI: Choosing card at index {} in game {}", bestIndex, gameId);
        send(() -> gameActions.answerInteraction(new InteractionAnswer.CardIndexChosen(bestIndex)));
    }

    // ===== Color Choice =====

    /** Baseline color/list-choice answer via {@code ColorChoiceAiStrategy}; Hard AI's override falls back here. */
    void handleColorChoice(GameData gameData) {
        handleActiveInteraction(gameData);
    }

    // ===== May Ability Choice =====

    /** Baseline may-ability answer via {@code MayAbilityChoiceAiStrategy}; Hard AI's override falls back here. */
    void handleMayAbilityChoice(GameData gameData) {
        handleActiveInteraction(gameData);
    }

    // ===== Registry-managed interactions (per-kind strategies) =====

    /**
     * Answers the active registry-managed interaction via its per-kind
     * {@link AiInteractionStrategy}. No-ops when no strategy matches (e.g. the
     * interaction kind has not been migrated yet).
     */
    void handleActiveInteraction(GameData gameData) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        if (active == null) {
            return;
        }
        AiInteractionStrategy<PendingInteraction> strategy = AiInteractionStrategies.forInteraction(active);
        if (strategy == null) {
            return;
        }
        send(() -> strategy.answer(active, contextFor(gameData, aiPlayerId)));

        // Mindslaver: prompts for the controlled player's interactions are routed to
        // the controlling player's connection, and the engine substitutes the acting
        // player when the controller answers (ActingSeat, in GameService.act). So
        // when this AI controls another player, also dispatch as that player — each
        // strategy self-guards on the interaction's player id, so at most one of the
        // two dispatches answers. The identity check skips this when the first
        // dispatch already answered (a new interaction may have replaced it).
        UUID controlledId = ActingSeat.controlledPlayer(gameData);
        if (controlledId != null && aiPlayerId.equals(ActingSeat.controllerOf(gameData, controlledId))
                && gameData.interaction.activeInteraction() == active) {
            send(() -> strategy.answer(active, contextFor(gameData, controlledId)));
        }
    }

    private AiInteractionContext contextFor(GameData gameData, UUID actingPlayerId) {
        return new AiInteractionContext(gameData, gameId, actingPlayerId, gameQueryService, gameActions);
    }

    // ===== Scry =====

    /** Baseline scry answer via {@code ScryAiStrategy}; Hard AI's override falls back here. */
    void handleScry(GameData gameData) {
        handleActiveInteraction(gameData);
    }

    // ===== Bottom Cards (mulligan) =====

    void handleBottomCards(GameData gameData) {
        Integer needsToBottom = gameData.playerNeedsToBottom.get(aiPlayerId);
        if (needsToBottom == null || needsToBottom <= 0) {
            return;
        }

        List<Card> hand = gameData.playerHands.get(aiPlayerId);
        if (hand == null) {
            return;
        }

        List<int[]> scoredIndices = new ArrayList<>();
        long landCount = hand.stream().filter(c -> c.hasType(CardType.LAND)).count();

        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            int score;
            if (card.hasType(CardType.LAND)) {
                score = landCount > 2 ? 1000 : -1000;
                if (landCount > 2) {
                    landCount--;
                }
            } else {
                score = gameData.manaValueOf(card);
            }
            scoredIndices.add(new int[]{i, score});
        }

        scoredIndices.sort((a, b) -> Integer.compare(b[1], a[1]));

        List<Integer> toBottom = new ArrayList<>();
        for (int i = 0; i < needsToBottom && i < scoredIndices.size(); i++) {
            toBottom.add(scoredIndices.get(i)[0]);
        }

        log.info("AI: Bottoming {} cards in game {}", toBottom.size(), gameId);
        send(() -> gameActions.handleBottomCards(new BottomCardsRequest(toBottom)));
    }

    // ===== Combat Damage Assignment =====

    /** Baseline combat damage assignment via {@code CombatDamageAssignmentAiStrategy}. */
    void handleCombatDamageAssignment(GameData gameData) {
        handleActiveInteraction(gameData);
    }

    // ===== Internal =====

    @FunctionalInterface
    private interface SendAction {
        void execute() throws Exception;
    }

    private void send(SendAction action) {
        try {
            action.execute();
        } catch (Exception e) {
            log.error("AI: Error sending message in game {}", gameId, e);
        }
    }
}
