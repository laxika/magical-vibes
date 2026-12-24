package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ManaClashEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.ChoosesCoinFlipResultsFirst;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * One round of Mana Clash: both coins are flipped, then the round's damage and, unless both came up heads, the next
 * round follow as steps of their own. Each round's damage is thus dealt separately (its ruling), and an answer that
 * damage waits for flips no coin again.
 */
@Component
@RequiredArgsConstructor
public class ManaClashEffectHandler implements NormalEffectHandlerBean, ChoosesCoinFlipResultsFirst {

    private final GameLogService gameLogService;
    private final CoinFlipService coinFlipService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ManaClashEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        UUID opponentId = entry.getTargetId();
        if (!gameData.playerIds.contains(opponentId)) {
            return;
        }

        String sourceName = entry.getCard().getName();
        String controllerName = gameData.playerIdToName.get(controllerId);
        String opponentName = gameData.playerIdToName.get(opponentId);

        List<CoinFlipService.CoinFlipResult> results =
                coinFlipService.flipEach(gameData, List.of(controllerId, opponentId));
        CoinFlipService.CoinFlipResult controllerResult = results.get(0);
        CoinFlipService.CoinFlipResult opponentResult = results.get(1);
        boolean controllerHeads = controllerResult.heads();
        boolean opponentHeads = opponentResult.heads();

        gameLogService.append(gameData, GameLog.text(sourceName + ": "
                + controllerName + " flips " + (controllerHeads ? "heads" : "tails")
                + coinFlipService.replacementDetails(controllerResult) + ", "
                + opponentName + " flips " + (opponentHeads ? "heads" : "tails")
                + coinFlipService.replacementDetails(opponentResult) + "."));

        entry.recordStep(StepKind.FLIP, StepOutcome.ofFlips((controllerHeads ? 1 : 0) + (opponentHeads ? 1 : 0),
                List.of(controllerId, opponentId),
                List.of(new StepOutcome.Flip(controllerId, controllerId, controllerHeads),
                        new StepOutcome.Flip(opponentId, opponentId, opponentHeads))));
        if (!controllerHeads || !opponentHeads) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1,
                    List.of(DealDamageEffect.to(Subjects.playersFlippedFor(false), 1), effect));
        }
    }
}
