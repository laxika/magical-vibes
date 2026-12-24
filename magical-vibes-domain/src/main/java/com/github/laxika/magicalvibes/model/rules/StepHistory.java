package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The steps and phases a {@link TurnHistory} records beginning ({@link StepEvent}), by the player whose step or phase it
 * was. A step or phase that was skipped never began (CR 500.11), so it isn't counted: the first upkeep of a turn whose
 * own upkeep step was skipped is the first one an effect added.
 *
 * <p>An event is recorded as its step or phase begins, before the abilities that trigger on it are matched, so they see
 * the step they trigger in counted.
 */
public final class StepHistory {

    private static final TurnHistory.Fold<Map<UUID, Map<StepTrigger.Moment, Integer>>> BEGUN_BY_PLAYER =
            new TurnHistory.Fold<>() {
                @Override
                public Map<UUID, Map<StepTrigger.Moment, Integer>> empty() {
                    return new HashMap<>();
                }

                @Override
                public Map<UUID, Map<StepTrigger.Moment, Integer>> copy(
                        Map<UUID, Map<StepTrigger.Moment, Integer>> answer) {
                    Map<UUID, Map<StepTrigger.Moment, Integer>> copy = new HashMap<>();
                    answer.forEach((playerId, begun) -> copy.put(playerId, new EnumMap<>(begun)));
                    return copy;
                }

                @Override
                public void add(Map<UUID, Map<StepTrigger.Moment, Integer>> answer, TurnHistory.Entry entry) {
                    if (entry.event() instanceof StepEvent step) {
                        answer.computeIfAbsent(step.activePlayerId(),
                                ignored -> new EnumMap<>(StepTrigger.Moment.class))
                                .merge(step.moment(), 1, Integer::sum);
                    }
                }
            };

    private StepHistory() {
    }

    /** How many times {@code moment} began, whoever's step or phase it was. */
    public static int count(TurnHistory history, StepTrigger.Moment moment) {
        int count = 0;
        for (Map<StepTrigger.Moment, Integer> begun : history.fold(BEGUN_BY_PLAYER).values()) {
            count += begun.getOrDefault(moment, 0);
        }
        return count;
    }

    /** How many times {@code moment} began as {@code playerId}'s step or phase. */
    public static int count(TurnHistory history, StepTrigger.Moment moment, UUID playerId) {
        Map<StepTrigger.Moment, Integer> begun = playerId == null ? null : history.fold(BEGUN_BY_PLAYER).get(playerId);
        return begun == null ? 0 : begun.getOrDefault(moment, 0);
    }

    /** How many main phases of {@code playerId} began, precombat and postcombat ones (CR 505.1). */
    public static int countMainPhases(TurnHistory history, UUID playerId) {
        return count(history, StepTrigger.Moment.PRECOMBAT_MAIN_PHASE, playerId)
                + count(history, StepTrigger.Moment.POSTCOMBAT_MAIN_PHASE, playerId);
    }
}
