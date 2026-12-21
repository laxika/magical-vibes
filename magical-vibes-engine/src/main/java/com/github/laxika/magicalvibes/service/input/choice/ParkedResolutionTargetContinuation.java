package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * The permanent or player the resolving stack entry acts on, chosen as it resolves: the permanent a spell targeted
 * that a token copies, a resolving modal's target, or the randomly selected opponent or one of their planeswalkers.
 * The choice becomes the parked entry's target and the entry resumes right away; when nothing more is asked the
 * answer ends with {@link Epilogue#SBA_MAY_THEN_AUTO_PASS}. A resolution must still be parked for it, else the answer
 * is refused and the prompt stays.
 */
@Component
@RequiredArgsConstructor
public class ParkedResolutionTargetContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final EffectResolutionService effectResolutionService;
    private final TriggerTargetQueueSupport queueSupport;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.CopyPermanentTargetedBySpell.class,
                PermanentChoiceContext.ResolvingModalTarget.class,
                PermanentChoiceContext.RandomOpponentDamageChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        if (gameData.pendingEffectResolutionEntry == null) {
            throw new IllegalStateException("No effect is waiting for this choice");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
        pendingEntry.setTargetId(chosenId);
        switch (context) {
            case PermanentChoiceContext.CopyPermanentTargetedBySpell copy ->
                    gameData.rerunCurrentEffectAfterInteraction = false;
            case PermanentChoiceContext.RandomOpponentDamageChoice choice ->
                    gameLogService.append(gameData, GameLog.builder().text(choice.sourceCard().getName()
                            + " chooses ").text(queueSupport.targetDisplayName(gameData, chosenId)).text(".").build());
            case PermanentChoiceContext.ResolvingModalTarget modal -> logModalTarget(gameData, chosenId, modal);
            default -> throw new IllegalStateException("Not a parked resolution's target choice: " + context);
        }
        effectResolutionService.resolveEffectsFrom(gameData, pendingEntry, gameData.pendingEffectResolutionIndex);
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    private void logModalTarget(GameData gameData, UUID chosenId, PermanentChoiceContext.ResolvingModalTarget context) {
        Permanent target = gameQueryService.findPermanentById(gameData, chosenId);
        if (gameData.playerIds.contains(chosenId)) {
            gameLogService.append(gameData, GameLog.builder().card(context.sourceCard())
                    .text("'s ability targets " + gameData.playerIdToName.get(chosenId) + ".").build());
        } else if (target != null) {
            gameLogService.append(gameData, GameLog.cardTextCard(context.sourceCard(), "'s ability targets ",
                    target.getCard(), "."));
        }
    }
}
