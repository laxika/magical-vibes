package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.OnlyMatchingCreaturesCanAttackThisCombatEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Adds the combat phases (or combat/main phase pairs) of an {@link AdditionalCombatPhaseEffect} to the turn. The turn
 * engine keeps separate queues for them: combat/main pairs, combat phases after a postcombat main phase, and combat
 * phases taken when a combat phase ends.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdditionalCombatPhaseEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AdditionalCombatPhaseEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (AdditionalCombatPhaseEffect) effect;
        if (e.count() <= 0) {
            return;
        }
        boolean mainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        if (e.onlyDuringMainPhase() && !mainPhase) {
            return;
        }
        if (e.afterSecondMainPhase() && gameData.postcombatMainPhasesBegunThisTurn > 1) {
            return;
        }

        int combatPhasesBefore = e.followedByMainPhase()
                ? addCombatMainPhasePairs(gameData, e, mainPhase)
                : addCombatPhases(gameData, e);

        List<CardEffect> beginningEffects = new ArrayList<>();
        if (e.additionalCombatBeginningEffect() != null) {
            beginningEffects.add(e.additionalCombatBeginningEffect());
        }
        if (e.onlyTargetCreaturesCanAttack()) {
            beginningEffects.add(OnlyMatchingCreaturesCanAttackThisCombatEffect.only(Set.copyOf(entry.getTargetIds())));
        }
        AdditionalCombatBeginningSupport.register(gameData, entry, beginningEffects, e.count(), combatPhasesBefore);

        gameLogService.append(gameData, GameLog.text(logText(e)));
        log.info("Game {} - {} queued {} additional combat phase(s){}", gameData.id, entry.getCard().getName(),
                e.count(), e.followedByMainPhase() ? " each followed by a main phase" : "");
    }

    /**
     * Queues combat/main phase pairs and returns how many combat phases begin before the first of them: one when they
     * wait for the turn's second main phase from its first.
     */
    private int addCombatMainPhasePairs(GameData gameData, AdditionalCombatPhaseEffect e, boolean mainPhase) {
        boolean deferredToSecondMain = e.afterSecondMainPhase() && gameData.currentStep == TurnStep.PRECOMBAT_MAIN;
        if (mainPhase && gameData.additionalCombatMainPhasePairsReturnStep == null) {
            gameData.additionalCombatMainPhasePairsReturnStep = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                    && !e.afterSecondMainPhase() ? TurnStep.BEGINNING_OF_COMBAT : TurnStep.END_STEP;
        }
        gameData.additionalCombatMainPhasePairs += e.count();
        if (deferredToSecondMain) {
            gameData.additionalCombatMainPhasePairsAfterSecondMain += e.count();
        }
        return deferredToSecondMain ? 1 : 0;
    }

    /**
     * Queues combat phases with no main phase between them. Resolved in a postcombat main phase they come straight
     * after it and the turn then goes to its end step; otherwise they are taken when the next combat phase ends,
     * which gives the same order of phases as adding them directly after a precombat main phase.
     */
    private int addCombatPhases(GameData gameData, AdditionalCombatPhaseEffect e) {
        if (gameData.currentStep == TurnStep.POSTCOMBAT_MAIN) {
            gameData.additionalCombatPhasesAfterMain += e.count();
            if (gameData.additionalCombatPhasesAfterMainReturnStep == null) {
                gameData.additionalCombatPhasesAfterMainReturnStep = TurnStep.END_STEP;
            }
        } else {
            gameData.additionalCombatPhasesOnly += e.count();
        }
        gameData.additionalCombatCreatedAfterUpkeepSteps = gameData.additionalUpkeepStepsAfterCombat > 0;
        return 0;
    }

    private static String logText(AdditionalCombatPhaseEffect e) {
        String after;
        if (e.afterSecondMainPhase()) {
            after = "After the second main phase this turn, there";
        } else if (e.onlyDuringMainPhase() || e.followedByMainPhase()) {
            after = "After this main phase, there";
        } else {
            after = "After this phase, there";
        }
        String combats = "additional combat " + TurnSupport.pluralize("phase", e.count());
        String text = e.count() == 1 ? after + " is an " + combats : after + " are " + e.count() + " " + combats;
        if (e.followedByMainPhase()) {
            text += e.count() == 1 ? " followed by an additional main phase"
                    : " followed by additional main " + TurnSupport.pluralize("phase", e.count());
        }
        return text + ".";
    }
}
