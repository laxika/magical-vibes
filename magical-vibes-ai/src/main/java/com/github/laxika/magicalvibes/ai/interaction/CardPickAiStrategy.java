package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Chooses the first cards offered, as many as may be chosen, leaving out each one whose mana value the total mana value
 * its context allows has no room for.
 */
class CardPickAiStrategy implements AiInteractionStrategy<PendingInteraction.CardPick> {

    @Override
    public Class<PendingInteraction.CardPick> handledType() {
        return PendingInteraction.CardPick.class;
    }

    @Override
    public void answer(PendingInteraction.CardPick interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.decidingPlayerId())) {
            return;
        }
        Integer maxTotalManaValue = interaction.context().maxTotalManaValue();
        int total = 0;
        List<UUID> chosen = new ArrayList<>();
        for (Card card : interaction.cards().subList(
                0, Math.min(interaction.count().max(), interaction.cards().size()))) {
            int manaValue = maxTotalManaValue == null ? 0 : ctx.gameData().manaValueOf(card);
            if (maxTotalManaValue == null || total + manaValue <= maxTotalManaValue) {
                chosen.add(card.getId());
                total += manaValue;
            }
        }
        ctx.gameActions().answerInteraction(new InteractionAnswer.CardsChosen(chosen));
    }
}
