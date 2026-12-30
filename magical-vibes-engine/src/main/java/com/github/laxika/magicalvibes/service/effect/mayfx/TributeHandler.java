package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.TributeEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Resolves the chosen opponent's tribute choice, asked before the creature enters (CR 702.104a): paying instructs it
 * to enter with the counters, put by that opponent as their own placement during the entry, and the paused entry
 * resumes. "If tribute wasn't paid" reads the choice (CR 702.104b), not the count put: a replacement that changes how
 * many counters are put doesn't undo it, and a creature that can't have +1/+1 counters can't be paid tribute.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TributeHandler implements MayEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final ObjectProvider<PreEntryChoiceSupport> preEntryChoiceSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TributeEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        TributeEffect tribute = ability.effects().stream()
                .filter(TributeEffect.class::isInstance)
                .map(TributeEffect.class::cast)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Tribute choice is missing its effect"));
        BattlefieldEntryRequest request = tribute.entryRequest();
        if (request == null) {
            throw new IllegalStateException("The tribute question has no paused entry");
        }
        Permanent entering = request.permanent();
        entering.answerEntryChoice(TributeEffect.class);
        boolean paid = accepted && !gameQueryService.counterReplacements().cantHavePlusOnePlusOneCounters(
                gameData, entering, request.controllerId());
        if (paid) {
            entering.enterWithCountersPutBy(player.getId(), CounterType.PLUS_ONE_PLUS_ONE, tribute.counterCount());
        }
        entering.setTributePaid(paid);

        gameLogService.append(gameData, GameLog.textCardText(player.getUsername()
                + (paid ? " pays tribute to " : " declines tribute for "), ability.sourceCard(), "."));
        log.info("Game {} - {} {} tribute for {}", gameData.id, player.getUsername(),
                paid ? "pays" : "declines", ability.sourceCard().getName());

        preEntryChoiceSupport.getObject().resumeEntry(gameData, request);
    }
}
