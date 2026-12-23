package com.github.laxika.magicalvibes.model;

import java.util.Set;
import java.util.UUID;

/**
 * A draw waiting in {@code GameData.pendingCardDraws} behind an open draw choice: one draw of an instruction already
 * under way ({@link #single}), or a whole draw instruction that hasn't started ({@link #instruction}), whose
 * replacement effects (Quantum Riddler's extra card, an Alms Collector of the drawer's choice) apply only once it is
 * performed (CR 614.6, 616.1); or what follows the draws of a modified event that waited: its end
 * ({@link #endOfModifiedEvent}), or the life its replacement makes the player lose ({@link #lifeLoss}).
 *
 * @param playerId            who draws, or loses the life; {@code null} for the end of a modified event
 * @param instructionAmount   how many cards the waiting instruction draws; {@code 0} for a single draw
 * @param endsModifiedEvent   whether this marks where the draws of a modified event that waited behind a draw choice
 *                            end, so the draws before it are drawn inside that event
 * @param appliedReplacements the sources whose replacement effects already applied to the event the draws are part of,
 *                            so they don't apply to them again (CR 614.5), as in
 *                            {@code GameData.drawReplacementsAppliedToCurrentDraw}; empty for a draw no replacement made
 * @param lifeLossSource      the name of the source whose replacement makes {@code playerId} lose 1 life after the
 *                            draws it made; {@code null} for a draw
 */
public record PendingCardDraw(UUID playerId, int instructionAmount, boolean endsModifiedEvent,
                              Set<UUID> appliedReplacements, String lifeLossSource) {

    public PendingCardDraw {
        appliedReplacements = appliedReplacements == null ? Set.of() : Set.copyOf(appliedReplacements);
    }

    /** One draw of an instruction already under way. */
    public static PendingCardDraw single(UUID playerId) {
        return single(playerId, Set.of());
    }

    /** One draw of an instruction already under way, a draw of an event {@code appliedReplacements} already modified. */
    public static PendingCardDraw single(UUID playerId, Set<UUID> appliedReplacements) {
        return new PendingCardDraw(playerId, 0, false, appliedReplacements, null);
    }

    /** A whole draw instruction of {@code amount} cards that hasn't started. */
    public static PendingCardDraw instruction(UUID playerId, int amount) {
        return instruction(playerId, amount, Set.of());
    }

    /** A whole draw instruction that hasn't started, of an event {@code appliedReplacements} already modified. */
    public static PendingCardDraw instruction(UUID playerId, int amount, Set<UUID> appliedReplacements) {
        return new PendingCardDraw(playerId, amount, false, appliedReplacements, null);
    }

    /**
     * The end of a modified event (an Alms Collector's two draws) whose draws waited behind a draw choice: reached
     * after them, it leaves the event, so a later draw is again the draw its instruction asked for (CR 614.6).
     */
    public static PendingCardDraw endOfModifiedEvent() {
        return new PendingCardDraw(null, 0, true, Set.of(), null);
    }

    /** The 1 life {@code source}'s replacement makes {@code playerId} lose (Blood Scrivener) once its draws are done. */
    public static PendingCardDraw lifeLoss(UUID playerId, String source) {
        return new PendingCardDraw(playerId, 0, false, Set.of(), source);
    }

    /** Whether this is a whole instruction rather than one draw of an instruction already under way. */
    public boolean isInstruction() {
        return instructionAmount > 0;
    }
}
