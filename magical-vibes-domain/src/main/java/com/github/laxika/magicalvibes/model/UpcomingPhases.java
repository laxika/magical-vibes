package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.List;

/**
 * The phases the current turn still has to go through. A turn no effect has added a phase to follows the order of
 * {@link TurnStep}; from the first added phase on, this list holds the whole rest of the turn. An added phase goes
 * directly after the phase it is added in, so the most recently created one comes first (CR 500.8).
 */
public final class UpcomingPhases {

    private final List<UpcomingPhase> phases = new ArrayList<>();
    private boolean planned;
    private boolean postcombatMainReached;
    private UpcomingPhase current;

    /** Forgets everything as a new turn begins. */
    public void clear() {
        phases.clear();
        planned = false;
        postcombatMainReached = false;
        current = null;
    }

    public void copyFrom(UpcomingPhases other) {
        phases.clear();
        phases.addAll(other.phases);
        planned = other.planned;
        postcombatMainReached = other.postcombatMainReached;
        current = other.current;
    }

    /** The phases to come, soonest first; empty while no effect has added a phase this turn. */
    public List<UpcomingPhase> phases() {
        return List.copyOf(phases);
    }

    /** Whether an effect has added a phase to this turn. */
    public boolean isPlanned() {
        return planned;
    }

    /** The phase the game is in when it was taken from this list, otherwise {@code null}. */
    public UpcomingPhase current() {
        return current;
    }

    /** Whether the game is in a beginning phase an effect added, or in one that is only an added upkeep step. */
    public boolean inAddedBeginningPhase() {
        return current != null && current.added()
                && (current.firstStep() == TurnStep.UNTAP || current.upkeepOnly());
    }

    /** Whether the phase the game is in has no step after {@code step}. */
    public boolean endsWith(TurnStep step) {
        return switch (step) {
            case DRAW, PRECOMBAT_MAIN, END_OF_COMBAT, POSTCOMBAT_MAIN, CLEANUP -> true;
            case UPKEEP -> current != null && current.upkeepOnly();
            default -> false;
        };
    }

    /**
     * Leaves the phase {@code step} belongs to and returns the first step of the phase that comes next, or {@code null}
     * when the turn is over.
     */
    public TurnStep enterNext(TurnStep step) {
        if (!planned) {
            List<UpcomingPhase> rest = ordinaryPhasesAfter(step);
            return rest.isEmpty() ? null : rest.getFirst().firstStep();
        }
        if (phases.isEmpty()) {
            current = null;
            return null;
        }
        current = phases.removeFirst();
        if (current.firstStep() == TurnStep.POSTCOMBAT_MAIN) {
            postcombatMainReached = true;
        }
        return current.firstStep();
    }

    /** Whether the next phase is one an effect added. */
    public boolean isAddedPhaseNext() {
        return !phases.isEmpty() && phases.getFirst().added();
    }

    /**
     * Leaves the current phase for another player's phase of the same kind, as Runed Terror's effect has it: the phases
     * to come stay as they are.
     */
    public void repeatForNextPlayer() {
        current = null;
    }

    /** Skips every phase before the end of the ending phase, as an effect that ends the turn does (CR 725.1d). */
    public void skipThroughEndingPhase() {
        current = null;
        for (int i = 0; i < phases.size(); i++) {
            if (phases.get(i).firstStep() == TurnStep.END_STEP) {
                phases.subList(0, i + 1).clear();
                return;
            }
        }
    }

    /** Lists the rest of the turn, which until now followed the ordinary order from {@code step}. */
    void plan(TurnStep step) {
        if (planned) {
            return;
        }
        phases.addAll(ordinaryPhasesAfter(step));
        planned = true;
        postcombatMainReached = step == TurnStep.POSTCOMBAT_MAIN || step == TurnStep.END_STEP || step == TurnStep.CLEANUP;
    }

    /** Adds the phases, in this order, directly after the current one. */
    void addFirst(List<UpcomingPhase> added) {
        phases.addAll(0, added);
        if (!postcombatMainReached) {
            // The turn's second main phase may now be another one: what waits for it to end moves along.
            List<UpcomingPhase> waiting = phases.stream().filter(UpcomingPhase::afterSecondMain).toList();
            phases.removeAll(waiting);
            addAfterSecondMain(waiting);
        }
    }

    /** Adds the phases directly after the turn's second main phase, which is still to come. */
    void addWaitingForSecondMain(List<UpcomingPhase> added) {
        addAfterSecondMain(added.stream().map(UpcomingPhase::waitingForSecondMain).toList());
    }

    private void addAfterSecondMain(List<UpcomingPhase> added) {
        for (int i = 0; i < phases.size(); i++) {
            if (phases.get(i).firstStep() == TurnStep.POSTCOMBAT_MAIN) {
                phases.addAll(i + 1, added);
                return;
            }
        }
    }

    List<UpcomingPhase> combats() {
        return phases.stream().filter(UpcomingPhase::isCombat).toList();
    }

    boolean postcombatMainReached() {
        return postcombatMainReached;
    }

    private static List<UpcomingPhase> ordinaryPhasesAfter(TurnStep step) {
        List<UpcomingPhase> rest = new ArrayList<>();
        for (TurnStep first : List.of(TurnStep.PRECOMBAT_MAIN, TurnStep.BEGINNING_OF_COMBAT, TurnStep.POSTCOMBAT_MAIN,
                TurnStep.END_STEP)) {
            if (step == null || first.ordinal() > step.ordinal()) {
                rest.add(UpcomingPhase.ordinary(first));
            }
        }
        return rest;
    }
}
