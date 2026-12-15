package com.github.laxika.magicalvibes.model.rules;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The life each player gained and lost as a {@link TurnHistory} records it ({@link LifeEvent}).
 *
 * <p>Life lost counts every loss, damage included (CR 120.3a) and life paid (paying life is losing it, CR 119.4): a
 * payment is a {@link LifeEvent.Lost} beside its {@link LifeEvent.Paid}, and only the loss is counted. A loss whose
 * payment was canceled ({@link LifeEvent.LossCanceled}, CR 734.1) is taken back, never below none.
 *
 * <p>The totals are answered from {@link TurnHistory#fold}s.
 */
public final class LifeHistory {

    /** The life each player gained, by player. */
    private static final TurnHistory.Fold<Map<UUID, Integer>> GAINED_BY_PLAYER = new TurnHistory.Fold<>() {
        @Override
        public Map<UUID, Integer> empty() {
            return new HashMap<>();
        }

        @Override
        public Map<UUID, Integer> copy(Map<UUID, Integer> answer) {
            return new HashMap<>(answer);
        }

        @Override
        public void add(Map<UUID, Integer> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof LifeEvent.Gained gained && gained.amount() > 0) {
                answer.merge(gained.playerId(), gained.amount(), Integer::sum);
            }
        }
    };

    /** The life each player lost, by player. */
    private static final TurnHistory.Fold<Map<UUID, Integer>> LOST_BY_PLAYER = new TurnHistory.Fold<>() {
        @Override
        public Map<UUID, Integer> empty() {
            return new HashMap<>();
        }

        @Override
        public Map<UUID, Integer> copy(Map<UUID, Integer> answer) {
            return new HashMap<>(answer);
        }

        @Override
        public void add(Map<UUID, Integer> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof LifeEvent.Lost lost && lost.amount() > 0) {
                answer.merge(lost.playerId(), lost.amount(), Integer::sum);
            } else if (entry.event() instanceof LifeEvent.LossCanceled canceled && canceled.amount() > 0) {
                answer.computeIfPresent(canceled.playerId(),
                        (playerId, total) -> total > canceled.amount() ? total - canceled.amount() : null);
            }
        }
    };

    private LifeHistory() {
    }

    /** How much life {@code playerId} gained. */
    public static int lifeGained(TurnHistory history, UUID playerId) {
        return playerId == null ? 0 : history.fold(GAINED_BY_PLAYER).getOrDefault(playerId, 0);
    }

    /** How much life {@code playerId} lost. */
    public static int lifeLost(TurnHistory history, UUID playerId) {
        return playerId == null ? 0 : history.fold(LOST_BY_PLAYER).getOrDefault(playerId, 0);
    }

    /** How much life each player who lost life lost, by player. */
    public static Map<UUID, Integer> lifeLostByPlayer(TurnHistory history) {
        return Map.copyOf(history.fold(LOST_BY_PLAYER));
    }
}
