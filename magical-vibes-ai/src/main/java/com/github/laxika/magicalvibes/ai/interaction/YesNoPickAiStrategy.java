package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Goes on with a process only when it costs nothing, plays from the pile worth more mana, and otherwise takes pile 1.
 */
class YesNoPickAiStrategy implements AiInteractionStrategy<PendingInteraction.YesNoPick> {

    @Override
    public Class<PendingInteraction.YesNoPick> handledType() {
        return PendingInteraction.YesNoPick.class;
    }

    @Override
    public void answer(PendingInteraction.YesNoPick interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.playerId())) {
            return;
        }
        boolean accepted = switch (interaction.context()) {
            case YesNoContext.PlayFromPile piles ->
                    pileValue(piles.pile1CardIds(), ctx) >= pileValue(piles.pile2CardIds(), ctx);
            case YesNoContext.TurnPileFaceUp ignored -> true;
            case YesNoContext.PileToHand ignored -> true;
            case YesNoContext.PutExiledPermanentOntoBattlefield ignored -> true;
            case YesNoContext.RevealNextCardForLife ignored -> false;
            case YesNoContext.SacrificeAgain ignored -> false;
            case YesNoContext.PayLifeToLookAtMore ignored -> false;
        };
        ctx.gameActions().answerInteraction(new InteractionAnswer.MayAbilityChosen(accepted));
    }

    private static int pileValue(List<UUID> cardIds, AiInteractionContext ctx) {
        return cardIds.stream()
                .map(ctx.gameData()::findExiledCard)
                .filter(Objects::nonNull)
                .map(ExiledCardEntry::card)
                .mapToInt(card -> Math.max(1, ctx.gameData().manaValueOf(card)))
                .sum();
    }
}
