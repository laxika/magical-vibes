package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.UUID;

/** Answers choices of cards in a list with the cards {@link LibraryRevealPick} chooses. */
@Slf4j
class LibraryRevealChoiceAiStrategy implements AiInteractionStrategy<PendingInteraction.LibraryRevealChoice> {

    @Override
    public Class<PendingInteraction.LibraryRevealChoice> handledType() {
        return PendingInteraction.LibraryRevealChoice.class;
    }

    @Override
    public void answer(PendingInteraction.LibraryRevealChoice interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.playerId())) {
            return;
        }

        List<UUID> chosen = LibraryRevealPick.of(interaction, ctx.gameData(), ctx.gameQueryService());
        log.info("AI: Choosing {} revealed cards in game {}", chosen.size(), ctx.gameId());
        ctx.gameActions().answerInteraction(new InteractionAnswer.CardsChosen(chosen));
    }
}
