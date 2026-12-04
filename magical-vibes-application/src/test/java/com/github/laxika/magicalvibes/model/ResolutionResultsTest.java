package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** What a resolution's scratchpad tells a later step about the permanents its removal steps named. */
class ResolutionResultsTest {

    private final UUID permanentId = UUID.randomUUID();
    private final UUID controllerId = UUID.randomUUID();

    @Nested
    @DisplayName("removedThisResolution")
    class RemovedThisResolution {

        @Test
        @DisplayName("Nothing is removed before any removal step")
        void nothingRemovedAtStart() {
            assertThat(ResolutionResults.EMPTY.removedThisResolution(permanentId)).isFalse();
        }

        @Test
        @DisplayName("A permanent a destroy, sacrifice, exile or return step recorded was removed")
        void removalStepOutcomeCounts() {
            for (StepKind kind : List.of(StepKind.DESTROY, StepKind.SACRIFICE, StepKind.EXILE, StepKind.RETURN)) {
                ResolutionResults results = ResolutionResults.EMPTY.withOutcome(kind,
                        StepOutcome.ofObjects(List.of(permanentId), List.of(controllerId)));

                assertThat(results.removedThisResolution(permanentId)).as(kind.name()).isTrue();
                assertThat(results.removedThisResolution(UUID.randomUUID())).as(kind.name()).isFalse();
            }
        }

        @Test
        @DisplayName("A permanent another kind of step recorded was not removed")
        void otherStepOutcomeDoesNotCount() {
            ResolutionResults results = ResolutionResults.EMPTY.withOutcome(StepKind.TAP,
                    StepOutcome.ofObjects(List.of(permanentId), List.of(controllerId)));

            assertThat(results.removedThisResolution(permanentId)).isFalse();
        }

        @Test
        @DisplayName("A recorded departure counts only when the permanent left the battlefield")
        void departureCountsOnlyWhenItLeft() {
            ResolutionResults left = ResolutionResults.EMPTY.withDepartures(List.of(new DepartureResult(permanentId,
                    Zone.GRAVEYARD, controllerId, UUID.randomUUID(), 2, 2, false, true, controllerId)));
            ResolutionResults stayed = ResolutionResults.EMPTY.withDepartures(List.of(new DepartureResult(permanentId,
                    Zone.BATTLEFIELD, null, null, 2, 2, false, false, controllerId)));

            assertThat(left.removedThisResolution(permanentId)).isTrue();
            assertThat(stayed.removedThisResolution(permanentId)).isFalse();
        }
    }
}
