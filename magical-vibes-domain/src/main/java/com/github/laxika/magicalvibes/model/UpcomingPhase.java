package com.github.laxika.magicalvibes.model;

import java.util.Objects;
import java.util.UUID;

/**
 * A phase the current turn still has to go through ({@link UpcomingPhases}). Two phases of the same kind are different
 * phases, so they are compared by identity.
 */
@InCopies(value = InCopies.Treatment.SHARED, why = "Never changed once made.")
public final class UpcomingPhase {

    private final TurnStep firstStep;
    private final boolean added;
    private final boolean upkeepOnly;
    private final boolean aggressive;
    private final boolean afterSecondMain;
    private final UUID playerId;

    private UpcomingPhase(TurnStep firstStep, boolean added, boolean upkeepOnly, boolean aggressive,
                          boolean afterSecondMain, UUID playerId) {
        this.firstStep = firstStep;
        this.added = added;
        this.upkeepOnly = upkeepOnly;
        this.aggressive = aggressive;
        this.afterSecondMain = afterSecondMain;
        this.playerId = playerId;
    }

    /** A phase the turn has without any effect, named by its first step. */
    static UpcomingPhase ordinary(TurnStep firstStep) {
        return new UpcomingPhase(firstStep, false, false, false, false, null);
    }

    public static UpcomingPhase additionalCombat() {
        return new UpcomingPhase(TurnStep.BEGINNING_OF_COMBAT, true, false, false, false, null);
    }

    /** An additional combat phase in which only creatures with aggressive may attack. */
    public static UpcomingPhase aggressiveCombat() {
        return new UpcomingPhase(TurnStep.BEGINNING_OF_COMBAT, true, false, true, false, null);
    }

    /** An additional main phase; only the turn's first main phase is a precombat one (CR 505.1a). */
    public static UpcomingPhase additionalMain() {
        return new UpcomingPhase(TurnStep.POSTCOMBAT_MAIN, true, false, false, false, null);
    }

    public static UpcomingPhase additionalBeginning() {
        return new UpcomingPhase(TurnStep.UNTAP, true, false, false, false, null);
    }

    /** The beginning phase an additional upkeep step after another phase creates, with no other step (CR 500.10). */
    public static UpcomingPhase additionalUpkeep() {
        return new UpcomingPhase(TurnStep.UPKEEP, true, true, false, false, null);
    }

    /** This added phase, made to wait for the turn's second main phase wherever that comes. */
    UpcomingPhase waitingForSecondMain() {
        return new UpcomingPhase(firstStep, added, upkeepOnly, aggressive, true, playerId);
    }

    /** This phase, taken by {@code player} as the active player. */
    UpcomingPhase takenBy(UUID player) {
        return Objects.equals(playerId, player) ? this
                : new UpcomingPhase(firstStep, added, upkeepOnly, aggressive, afterSecondMain, player);
    }

    public TurnStep firstStep() {
        return firstStep;
    }

    /** The player who takes this phase as the active player. */
    public UUID playerId() {
        return playerId;
    }

    /** Whether an effect added this phase to the turn. */
    public boolean added() {
        return added;
    }

    boolean upkeepOnly() {
        return upkeepOnly;
    }

    public boolean aggressive() {
        return aggressive;
    }

    boolean afterSecondMain() {
        return afterSecondMain;
    }

    boolean isCombat() {
        return firstStep == TurnStep.BEGINNING_OF_COMBAT;
    }
}
