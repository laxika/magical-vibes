package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StepHistoryTest {

    private final UUID player = UUID.randomUUID();
    private final UUID opponent = UUID.randomUUID();

    @Test
    @DisplayName("Steps are counted by kind, for one player or for all")
    void countsStepsByKindAndPlayer() {
        TurnHistory history = begin(begin(begin(TurnHistory.EMPTY, StepTrigger.Moment.UPKEEP, player),
                StepTrigger.Moment.UPKEEP, opponent), StepTrigger.Moment.UPKEEP, player);

        assertThat(StepHistory.count(history, StepTrigger.Moment.UPKEEP, player)).isEqualTo(2);
        assertThat(StepHistory.count(history, StepTrigger.Moment.UPKEEP)).isEqualTo(3);
        assertThat(StepHistory.count(history, StepTrigger.Moment.END_STEP, player)).isZero();
        assertThat(StepHistory.count(history, StepTrigger.Moment.UPKEEP, null)).isZero();
    }

    @Test
    @DisplayName("The second main phase is one main phase, though it begins with an event of its own")
    void secondMainPhaseCountsOnce() {
        TurnHistory history = begin(begin(begin(TurnHistory.EMPTY, StepTrigger.Moment.PRECOMBAT_MAIN_PHASE, player),
                StepTrigger.Moment.POSTCOMBAT_MAIN_PHASE, player), StepTrigger.Moment.SECOND_MAIN_PHASE, player);

        assertThat(StepHistory.countMainPhases(history, player)).isEqualTo(2);
    }

    private static TurnHistory begin(TurnHistory history, StepTrigger.Moment moment, UUID playerId) {
        return history.append(new StepEvent(moment, playerId), playerId);
    }
}
