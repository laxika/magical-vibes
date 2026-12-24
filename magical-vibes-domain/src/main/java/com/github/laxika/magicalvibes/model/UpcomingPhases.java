package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * What the current turn still has to go through: the steps added to the phase it is in, then its phases. A turn no effect has added a phase to follows the order of
 * {@link TurnStep}; from the first added phase on, this list holds the whole rest of the turn. An added phase goes
 * directly after the phase it is added in, so the most recently created one comes first (CR 500.8).
 *
 * <p>An added step goes directly after the step it is added in (CR 500.9), and what is still to come of them is dropped
 * with the rest of the phase when that is left early.
 *
 * <p>While Runed Terror's effect makes the players take their phases sequentially, the list holds each player's own
 * phase of every kind, in the order they are taken ({@link #takeSequentially}).
 */
@InCopies(InCopies.Treatment.COPIED)
public final class UpcomingPhases {

    private static final List<TurnStep> ORDINARY_FIRST_STEPS = List.of(TurnStep.UNTAP, TurnStep.PRECOMBAT_MAIN,
            TurnStep.BEGINNING_OF_COMBAT, TurnStep.POSTCOMBAT_MAIN, TurnStep.END_STEP);

    private final List<UpcomingPhase> phases = new ArrayList<>();
    /** The players whose second main phase has begun. */
    private final Set<UUID> secondMainReachedBy = new HashSet<>();
    private boolean planned;
    private boolean sequential;
    private boolean inSecondMain;
    private UpcomingPhase current;
    /** The steps still to come that were added after the current one, soonest first. */
    private final List<TurnStep> addedSteps = new ArrayList<>();
    /** During an added step, the phase's own step the added ones follow; otherwise {@code null}. */
    private TurnStep stepBeforeAdded;

    /** Forgets everything as a new turn begins. */
    public void clear() {
        phases.clear();
        secondMainReachedBy.clear();
        planned = false;
        sequential = false;
        inSecondMain = false;
        current = null;
        dropAddedSteps();
    }

    /** The phases to come, soonest first; empty while no effect has added a phase this turn. */
    public List<UpcomingPhase> phases() {
        return List.copyOf(phases);
    }

    /** Whether the rest of the turn is listed, because an effect added a phase or made the phases sequential. */
    public boolean isPlanned() {
        return planned;
    }

    /** Whether the players take their phases sequentially. */
    public boolean isSequential() {
        return sequential;
    }

    /** The phase the game is in when it was taken from this list, otherwise {@code null}. */
    public UpcomingPhase current() {
        return current;
    }

    /** The player whose phase this is, {@code activePlayerId} unless the list says otherwise. */
    public UUID currentPlayerId(UUID activePlayerId) {
        return current != null && current.playerId() != null ? current.playerId() : activePlayerId;
    }

    /** Whether the game is in a beginning phase an effect added, or in one that is only an added upkeep step. */
    public boolean inAddedBeginningPhase() {
        return current != null && current.added()
                && (current.firstStep() == TurnStep.UNTAP || current.upkeepOnly());
    }

    /** Whether an effect added the step the game is in, alone or with the phase it belongs to. */
    public boolean inAddedStep() {
        return stepBeforeAdded != null || current != null && current.added();
    }

    /** The steps still to come that were added after the current one, soonest first. */
    public List<TurnStep> addedSteps() {
        return List.copyOf(addedSteps);
    }

    /** Adds {@code step} to the phase, directly after the step the game is in (CR 500.9). */
    public void addAfterThisStep(TurnStep step) {
        addedSteps.addFirst(step);
    }

    /**
     * Leaves {@code step} for the next one of its phase: the first of those added after it or, when they are over, the
     * one after the phase's own step they followed.
     *
     * @return the next step, or {@code null} when the phase is over
     */
    public TurnStep enterNextStep(TurnStep step) {
        TurnStep ownStep = stepBeforeAdded != null ? stepBeforeAdded : step;
        if (!addedSteps.isEmpty()) {
            stepBeforeAdded = ownStep;
            return addedSteps.removeFirst();
        }
        stepBeforeAdded = null;
        return endsWith(ownStep) ? null : ownStep.next();
    }

    private void dropAddedSteps() {
        addedSteps.clear();
        stepBeforeAdded = null;
    }

    /** Whether the phase the game is in has no step of its own after {@code step}. */
    private boolean endsWith(TurnStep step) {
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
        dropAddedSteps();
        if (!planned) {
            List<UpcomingPhase> rest = ordinaryPhasesAfter(step, null);
            return rest.isEmpty() ? null : rest.getFirst().firstStep();
        }
        inSecondMain = false;
        if (phases.isEmpty()) {
            current = null;
            return null;
        }
        current = phases.removeFirst();
        if (current.firstStep() == TurnStep.POSTCOMBAT_MAIN) {
            inSecondMain = secondMainReachedBy.add(current.playerId());
        }
        return current.firstStep();
    }

    /**
     * Skips every phase of {@code playerId} before the end of their ending phase, as an effect that ends the turn does
     * (CR 725.1d).
     */
    public void skipThroughEndingPhase(UUID playerId) {
        dropAddedSteps();
        current = null;
        inSecondMain = false;
        for (int i = 0; i < phases.size(); i++) {
            if (phases.get(i).firstStep() == TurnStep.END_STEP && Objects.equals(phases.get(i).playerId(), playerId)) {
                phases.subList(0, i + 1).clear();
                return;
            }
        }
    }

    /** Lists the rest of {@code playerId}'s turn, which until now followed the ordinary order from {@code step}. */
    void plan(TurnStep step, UUID playerId) {
        if (planned) {
            return;
        }
        phases.addAll(ordinaryPhasesAfter(step, playerId));
        planned = true;
        inSecondMain = step == TurnStep.POSTCOMBAT_MAIN;
        if (inSecondMain || step == TurnStep.END_STEP || step == TurnStep.CLEANUP) {
            secondMainReachedBy.add(playerId);
        }
    }

    /**
     * Gives each of {@code players} a phase of their own for the ordinary phase that is ending and for every one still
     * to come. The first of them is the player whose phase is ending. The phases an effect added stay directly after
     * that player's own phase (CR 500.8).
     */
    void takeSequentially(List<UUID> players) {
        if (sequential) {
            return;
        }
        sequential = true;
        UUID first = players.getFirst();
        List<UUID> others = players.subList(1, players.size());
        List<UpcomingPhase> rest = List.copyOf(phases);
        phases.clear();
        TurnStep kind = rest.stream().filter(phase -> !phase.added()).findFirst()
                .map(phase -> ORDINARY_FIRST_STEPS.get(ORDINARY_FIRST_STEPS.indexOf(phase.firstStep()) - 1))
                .orElse(TurnStep.END_STEP);
        for (UpcomingPhase phase : rest) {
            if (!phase.added()) {
                addOrdinary(kind, others);
                kind = phase.firstStep();
            }
            phases.add(phase.takenBy(first));
        }
        addOrdinary(kind, others);
    }

    private void addOrdinary(TurnStep firstStep, List<UUID> players) {
        players.forEach(playerId -> phases.add(UpcomingPhase.ordinary(firstStep).takenBy(playerId)));
    }

    /** Ends the sequence: {@code playerId} goes on with their turn as normal, and no other player's phase follows. */
    void endSequence(UUID playerId) {
        sequential = false;
        phases.removeIf(phase -> !Objects.equals(phase.playerId(), playerId));
    }

    /** Adds the phases, in this order, directly after the current one, which is {@code playerId}'s. */
    void addFirst(List<UpcomingPhase> added, UUID playerId) {
        phases.addAll(0, added.stream().map(phase -> phase.takenBy(playerId)).toList());
        if (!secondMainReachedBy.contains(playerId)) {
            // The player's second main phase may now be another one: what waits for it to end moves along.
            List<UpcomingPhase> waiting = phases.stream()
                    .filter(phase -> phase.afterSecondMain() && Objects.equals(phase.playerId(), playerId)).toList();
            phases.removeAll(waiting);
            addAfterSecondMain(waiting, playerId);
        }
    }

    /** Adds the phases directly after {@code playerId}'s second main phase, which is still to come. */
    void addWaitingForSecondMain(List<UpcomingPhase> added, UUID playerId) {
        addAfterSecondMain(added.stream().map(phase -> phase.takenBy(playerId).waitingForSecondMain()).toList(), playerId);
    }

    private void addAfterSecondMain(List<UpcomingPhase> added, UUID playerId) {
        for (int i = 0; i < phases.size(); i++) {
            if (phases.get(i).firstStep() == TurnStep.POSTCOMBAT_MAIN
                    && Objects.equals(phases.get(i).playerId(), playerId)) {
                phases.addAll(i + 1, added);
                return;
            }
        }
    }

    List<UpcomingPhase> combats() {
        return phases.stream().filter(UpcomingPhase::isCombat).toList();
    }

    /** Whether the game is in the second main phase of the player whose phase it is. */
    boolean inSecondMain() {
        return inSecondMain;
    }

    /** Whether {@code playerId}'s second main phase has begun, or was passed before the phases were listed. */
    boolean secondMainReachedBy(UUID playerId) {
        return secondMainReachedBy.contains(playerId);
    }

    private static List<UpcomingPhase> ordinaryPhasesAfter(TurnStep step, UUID playerId) {
        return ORDINARY_FIRST_STEPS.stream()
                .filter(first -> first != TurnStep.UNTAP && (step == null || first.ordinal() > step.ordinal()))
                .map(first -> UpcomingPhase.ordinary(first).takenBy(playerId)).toList();
    }
}
