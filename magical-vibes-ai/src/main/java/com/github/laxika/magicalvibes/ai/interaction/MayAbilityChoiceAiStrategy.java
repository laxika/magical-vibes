package com.github.laxika.magicalvibes.ai.interaction;

import java.util.UUID;
import java.util.Objects;
import java.util.List;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.PendingPileStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import lombok.extern.slf4j.Slf4j;

/**
 * Answers may-ability choices: the baseline AI always accepts, except to repeat a process any number of times ("you may
 * repeat this process any number of times"), which would go on until it can't pay for one more, to exile one more card
 * than it may keep ({@link PushYourLuck}), and to choose between two piles of cards for itself, of which it takes the one
 * worth more. Hard AI overrides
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

        PendingPileStep piles = ctx.gameData().peekPendingInteraction(PendingPileStep.class);
        boolean accepted = piles != null && piles.effect().chooser() instanceof PlayerSubject.You
                ? pileValue(piles.pile1Ids(), ctx) >= pileValue(piles.pile2Ids(), ctx)
                : PushYourLuck.exilesAnother(ctx.gameData()).orElseGet(() -> !asksToRepeat(ctx.gameData()));
        log.info("AI: {} may ability in game {}", accepted ? "Accepting" : "Declining", ctx.gameId());
        ctx.gameActions().answerInteraction(new InteractionAnswer.MayAbilityChosen(accepted));
    }

    /** The total mana value of the exiled or graveyard cards of a pile, each worth at least one. */
    private static int pileValue(List<UUID> cardIds, AiInteractionContext ctx) {
        return cardIds.stream()
                .map(cardId -> {
                    ExiledCardEntry exiled = ctx.gameData().findExiledCard(cardId);
                    return exiled == null ? ctx.gameQueryService().findCardInGraveyardById(ctx.gameData(), cardId)
                            : exiled.card();
                })
                .filter(Objects::nonNull)
                .mapToInt(card -> Math.max(1, ctx.gameData().manaValueOf(card)))
                .sum();
    }

    private static boolean asksToRepeat(GameData gameData) {
        return !gameData.pendingMayAbilities.isEmpty() && gameData.pendingMayAbilities.getFirst().effects().stream()
                .anyMatch(effect -> effect instanceof RepeatEffect repeat
                        && repeat.loop() instanceof RepeatEffect.MayRepeat);
    }
}
