package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.UpcomingPhase;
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
        List<UpcomingPhase> phases = new ArrayList<>();
        for (int i = 0; i < e.count(); i++) {
            phases.add(UpcomingPhase.additionalCombat());
            if (e.followedByMainPhase()) {
                phases.add(UpcomingPhase.additionalMain());
            }
        }
        List<Integer> combatPhases = e.afterSecondMainPhase()
                ? gameData.addPhasesAfterSecondMainPhase(phases) : gameData.addPhasesAfterThisPhase(phases);
        if (combatPhases.isEmpty()) {
            return;
        }

        List<CardEffect> beginningEffects = new ArrayList<>();
        if (e.additionalCombatBeginningEffect() != null) {
            beginningEffects.add(e.additionalCombatBeginningEffect());
        }
        if (e.onlyTargetCreaturesCanAttack()) {
            beginningEffects.add(OnlyMatchingCreaturesCanAttackThisCombatEffect.only(Set.copyOf(entry.getTargetIds())));
        }
        AdditionalCombatBeginningSupport.register(gameData, entry, beginningEffects, combatPhases);

        gameLogService.append(gameData, GameLog.text(logText(e)));
        log.info("Game {} - {} queued {} additional combat phase(s){}", gameData.id, entry.getCard().getName(),
                e.count(), e.followedByMainPhase() ? " each followed by a main phase" : "");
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
