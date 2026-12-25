package com.github.laxika.magicalvibes.model;

import java.util.UUID;

/**
 * A triggered ability waiting to be put on the stack with a mode or targets to choose (CR 603.3c, 603.3d), queued among
 * {@link GameData#pendingInteractions} until its turn in its {@link GameData#triggerBatchOpen batch}.
 */
public interface WaitingTrigger {

    /** The player who controls the ability, whose place in turn order is its place in the batch (CR 603.3b). */
    UUID controllerId();

    /** The entry the stack door parked for the ability, which the choice finishes. */
    StackEntry triggerRecord();

    /** Whether the ability is of the batch being put on the stack, not one that triggered during that. */
    default boolean isInTriggerBatch() {
        return triggerRecord() == null || triggerRecord().isInTriggerBatch();
    }
}
