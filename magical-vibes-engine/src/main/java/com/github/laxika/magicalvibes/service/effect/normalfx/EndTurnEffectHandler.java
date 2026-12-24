package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EndTurnEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class EndTurnEffectHandler implements NormalEffectHandlerBean {

    /** The choices the stack door queues for a triggered ability it holds until they are made. */
    private static final List<Class<? extends PermanentChoiceContext>> STACK_DOOR_CHOICES = List.of(
            PermanentChoiceContext.TriggeredModalTrigger.class,
            PermanentChoiceContext.AttackTriggerTarget.class,
            PermanentChoiceContext.PucasMischiefOwnTarget.class,
            PermanentChoiceContext.SpellGraveyardTargetTrigger.class,
            PermanentChoiceContext.ETBTokenMultiTargetTrigger.class,
            PermanentChoiceContext.ETBSpellTargetTrigger.class,
            PermanentChoiceContext.EntersTriggerTarget.class,
            PermanentChoiceContext.SagaChapterTarget.class,
            PermanentChoiceContext.SagaChapterPlayerTarget.class,
            PermanentChoiceContext.SagaChapterGraveyardTarget.class);

    private final TurnSupport turnSupport;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EndTurnEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // Rule 725.1a: Triggered abilities that haven't been put on the stack yet cease to exist, including those the
        // stack door holds while their controller would choose a mode or targets (Festering Goblin dying to Ultima).
        gameData.pendingMayAbilities.clear();
        STACK_DOOR_CHOICES.forEach(gameData::clearPendingInteractions);

        // Before the skip to cleanup, so the cleanup discard prompt sees the spell already in exile.
        turnSupport.exileStackEntries(gameData, entry, "end the turn");

        // Rule 725.1d: Remove creatures from combat. A delayed "at end of combat" ability has no stated duration,
        // so it survives the skipped combat and waits for the next end of combat (CR 603.7b).
        turnSupport.clearCombatState(gameData);

        // Rule 725.1d: Skip to cleanup step
        turnSupport.skipToCleanupStep(gameData);

        gameLogService.append(gameData, GameLog.text("The turn ends."));
        log.info("Game {} - End the turn effect resolved, skipping to cleanup", gameData.id);
    }
}
