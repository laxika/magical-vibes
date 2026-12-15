package com.github.laxika.magicalvibes.model.rules;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The status changes a {@link TurnHistory} records that are no zone change: lands tapped for mana (CR 106.12) and
 * permanents turned face up (CR 708.8), with the player who controlled each as it was turned face up.
 *
 * <p>Whether a permanent was turned face up, which static abilities ask in the layered pass, is answered from a
 * {@link TurnHistory#fold}.
 */
public final class PermanentStatusHistory {

    /** The permanents turned face up. */
    private static final TurnHistory.Fold<Set<UUID>> TURNED_FACE_UP = new TurnHistory.Fold<>() {
        @Override
        public Set<UUID> empty() {
            return new HashSet<>();
        }

        @Override
        public Set<UUID> copy(Set<UUID> answer) {
            return new HashSet<>(answer);
        }

        @Override
        public void add(Set<UUID> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof PermanentChangeEvent change
                    && change.change() == PermanentChange.TURNED_FACE_UP) {
                answer.add(change.permanent().getId());
            }
        }
    };

    private PermanentStatusHistory() {
    }

    /** Whether {@code playerId} tapped a land for mana. */
    public static boolean tappedLandForMana(TurnHistory history, UUID playerId) {
        return playerId != null && history.events(TapEvent.LandTappedForMana.class)
                .anyMatch(tapped -> playerId.equals(tapped.tappingPlayerId()));
    }

    /** Whether the permanent {@code permanentId} was turned face up. */
    public static boolean turnedFaceUp(TurnHistory history, UUID permanentId) {
        return permanentId != null && history.fold(TURNED_FACE_UP).contains(permanentId);
    }

    /** Whether a permanent {@code controllerId} controlled was turned face up. */
    public static boolean permanentTurnedFaceUpUnder(TurnHistory history, UUID controllerId) {
        return controllerId != null && history.events(PermanentChangeEvent.class)
                .anyMatch(change -> change.change() == PermanentChange.TURNED_FACE_UP
                        && controllerId.equals(change.controllerId()));
    }
}
