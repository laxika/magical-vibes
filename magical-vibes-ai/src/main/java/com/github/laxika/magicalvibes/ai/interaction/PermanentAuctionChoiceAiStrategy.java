package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import lombok.extern.slf4j.Slf4j;

import java.util.Comparator;
import java.util.List;

/**
 * Answers a permanent-auction pick (e.g. Thieves' Auction): the AI grabs the highest-mana-value
 * card it can put onto the battlefield.
 */
@Slf4j
class PermanentAuctionChoiceAiStrategy implements AiInteractionStrategy<PendingInteraction.PermanentAuctionChoice> {

    @Override
    public Class<PendingInteraction.PermanentAuctionChoice> handledType() {
        return PendingInteraction.PermanentAuctionChoice.class;
    }

    @Override
    public void answer(PendingInteraction.PermanentAuctionChoice interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.choosingPlayerId())) {
            return;
        }

        Card pick = interaction.offeredCards().stream()
                .max(Comparator.comparingInt((Card ranked) -> ctx.gameData().manaValueOf(ranked)))
                .orElse(null);
        if (pick == null) {
            return;
        }

        log.info("AI: Picking {} in permanent auction in game {}", pick.getName(), ctx.gameId());
        ctx.gameActions().answerInteraction(
                new InteractionAnswer.CardsChosen(List.of(pick.getId())));
    }
}
