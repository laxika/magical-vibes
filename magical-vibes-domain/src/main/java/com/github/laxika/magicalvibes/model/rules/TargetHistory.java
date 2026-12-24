package com.github.laxika.magicalvibes.model.rules;

import java.util.UUID;

/**
 * What a {@link TurnHistory} records of spells and abilities targeting players and permanents ({@link TargetEvent}).
 */
public final class TargetHistory {

    private TargetHistory() {
    }

    /**
     * Whether {@code targetId} became the target of a spell or ability before {@code event}, the event being matched,
     * which {@code history} holds as it was emitted (a view's pending entry, {@link TurnHistory#withPending}): "for the
     * first time each turn" counts every earlier targeting, whether or not an ability watched it then.
     */
    public static boolean becameTargetBefore(TurnHistory history, TargetEvent event, UUID targetId) {
        return history.events(TargetEvent.class).takeWhile(earlier -> earlier != event)
                .anyMatch(earlier -> earlier.targetIds().contains(targetId));
    }
}
