package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.UpcomingPhase;
import com.github.laxika.magicalvibes.model.rules.StepEvent;
import com.github.laxika.magicalvibes.model.rules.StepHistory;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Adds phases to the current turn as an effect does, reads the added phases still to come, and sets how many main and
 * combat phases the turn has had.
 */
public final class PhaseFixtures {

    private PhaseFixtures() {
    }

    /**
     * Makes it a turn in which {@code count} main phases of the active player have begun, a new one when more already
     * have.
     */
    public static void setMainPhasesBegun(GameData gameData, int count) {
        if (StepHistory.countMainPhases(gameData.turnHistory(), gameData.activePlayerId) > count) {
            gameData.beginTurnRecords();
        }
        for (int begun = StepHistory.countMainPhases(gameData.turnHistory(), gameData.activePlayerId); begun < count;
             begun++) {
            begin(gameData, begun == 0 ? StepTrigger.Moment.PRECOMBAT_MAIN_PHASE
                    : StepTrigger.Moment.POSTCOMBAT_MAIN_PHASE);
        }
    }

    /**
     * Makes it a turn in which {@code count} combat phases have begun, a new one when more already have; the ones added
     * are the active player's.
     */
    public static void setCombatPhasesBegun(GameData gameData, int count) {
        if (gameData.combatPhasesThisTurn() > count) {
            gameData.beginTurnRecords();
        }
        for (int begun = gameData.combatPhasesThisTurn(); begun < count; begun++) {
            begin(gameData, StepTrigger.Moment.BEGINNING_OF_COMBAT);
        }
    }

    /** Records that {@code moment} began as the active player's step or phase, after what already happened. */
    public static void begin(GameData gameData, StepTrigger.Moment moment) {
        gameData.drainRulesEvents();
        gameData.recordEarlierThisTurn(new StepEvent(moment, gameData.activePlayerId));
    }

    /** How many end steps of the active player have begun this turn. */
    public static int endStepsBegun(GameData gameData) {
        return StepHistory.count(gameData.turnHistory(), StepTrigger.Moment.END_STEP, gameData.activePlayerId);
    }

    /** Adds {@code count} combat phases after the current phase, with no main phase between them. */
    public static void addCombatPhases(GameData gameData, int count) {
        gameData.addPhasesAfterThisPhase(Collections.nCopies(count, UpcomingPhase.additionalCombat()));
    }

    /** Adds {@code count} combat phases, each followed by a main phase, after the current phase. */
    public static void addCombatMainPhasePairs(GameData gameData, int count) {
        List<UpcomingPhase> phases = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            phases.add(UpcomingPhase.additionalCombat());
            phases.add(UpcomingPhase.additionalMain());
        }
        gameData.addPhasesAfterThisPhase(phases);
    }

    /** Adds {@code count} upkeep steps after the current phase. */
    public static void addUpkeepSteps(GameData gameData, int count) {
        gameData.addPhasesAfterThisPhase(Collections.nCopies(count, UpcomingPhase.additionalUpkeep()));
    }

    /** How many added combat phases are still to come that no added main phase follows. */
    public static int addedCombatPhases(GameData gameData) {
        return countAddedCombats(gameData, false);
    }

    /** How many added combat phases are still to come that an added main phase follows. */
    public static int addedCombatMainPhasePairs(GameData gameData) {
        return countAddedCombats(gameData, true);
    }

    /** The first step of each phase still to come, soonest first; empty when no effect has added a phase. */
    public static List<TurnStep> upcomingPhases(GameData gameData) {
        return gameData.turnRecords.upcomingPhases.phases().stream().map(UpcomingPhase::firstStep).toList();
    }

    private static int countAddedCombats(GameData gameData, boolean followedByMain) {
        List<UpcomingPhase> phases = gameData.turnRecords.upcomingPhases.phases();
        int count = 0;
        for (int i = 0; i < phases.size(); i++) {
            if (!phases.get(i).added() || phases.get(i).firstStep() != TurnStep.BEGINNING_OF_COMBAT) {
                continue;
            }
            boolean mainFollows = i + 1 < phases.size() && phases.get(i + 1).added()
                    && phases.get(i + 1).firstStep() == TurnStep.POSTCOMBAT_MAIN;
            if (mainFollows == followedByMain) {
                count++;
            }
        }
        return count;
    }
}
