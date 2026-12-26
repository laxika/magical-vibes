package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import lombok.extern.slf4j.Slf4j;

/**
 * Answers may-ability choices: the baseline AI always accepts, except to repeat a process any number of times ("you may
 * repeat this process any number of times"), which would go on until it can't pay for one more. Hard AI overrides
 * {@code AiDecisionEngine.handleMayAbilityChoice} with a board-aware evaluation and
 * only falls back here when the choice is not its own.
 */
@Slf4j
class MayAbilityChoiceAiStrategy implements AiInteractionStrategy<PendingInteraction.MayAbilityChoice> {

    @Override
    public Class<PendingInteraction.MayAbilityChoice> handledType() {
        return PendingInteraction.MayAbilityChoice.class;
    }

    @Override
    public void answer(PendingInteraction.MayAbilityChoice interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.playerId())) {
            return;
        }

        boolean accepted = !asksToRepeat(ctx.gameData());
        log.info("AI: {} may ability in game {}", accepted ? "Accepting" : "Declining", ctx.gameId());
        ctx.gameActions().answerInteraction(new InteractionAnswer.MayAbilityChosen(accepted));
    }

    private static boolean asksToRepeat(GameData gameData) {
        return !gameData.pendingMayAbilities.isEmpty() && gameData.pendingMayAbilities.getFirst().effects().stream()
                .anyMatch(effect -> effect instanceof RepeatEffect repeat
                        && repeat.loop() instanceof RepeatEffect.MayRepeat);
    }
}
