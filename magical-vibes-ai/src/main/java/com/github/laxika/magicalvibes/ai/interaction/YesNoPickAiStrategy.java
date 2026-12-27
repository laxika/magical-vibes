package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;

/**
 * Goes on with a process only when it costs nothing, and otherwise takes pile 1.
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
            case YesNoContext.TurnPileFaceUp ignored -> true;
            case YesNoContext.PileToHand ignored -> true;
            case YesNoContext.RevealNextCardForLife ignored -> false;
            case YesNoContext.PayLifeToLookAtMore ignored -> false;
        };
        ctx.gameActions().answerInteraction(new InteractionAnswer.MayAbilityChosen(accepted));
    }
}
