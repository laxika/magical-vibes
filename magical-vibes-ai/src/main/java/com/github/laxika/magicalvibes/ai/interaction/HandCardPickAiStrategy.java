package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import lombok.extern.slf4j.Slf4j;

import java.util.Comparator;
import java.util.List;

/**
 * Chooses the card of highest mana value from the hand of another player. A card in the AI's own hand is chosen by its
 * decision engine, as every {@link PendingInteraction.HandChoice} is.
 */
@Slf4j
class HandCardPickAiStrategy implements AiInteractionStrategy<PendingInteraction.HandCardPick> {

    @Override
    public Class<PendingInteraction.HandCardPick> handledType() {
        return PendingInteraction.HandCardPick.class;
    }

    @Override
    public void answer(PendingInteraction.HandCardPick interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.decidingPlayerId())) {
            return;
        }
        List<Card> hand = ctx.gameData().playerHands.get(interaction.handOwnerId());
        List<Integer> validIndices = interaction.validIndices();
        if (hand == null || validIndices.isEmpty()) {
            return;
        }

        int chosenIndex = validIndices.stream()
                .max(Comparator.comparingInt(index -> ctx.gameData().manaValueOf(hand.get(index))))
                .orElseThrow();
        log.info("AI: Choosing card {} from another player's hand in game {}", chosenIndex, ctx.gameId());
        ctx.gameActions().answerInteraction(new InteractionAnswer.CardIndexChosen(chosenIndex));
    }
}
