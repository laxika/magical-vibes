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

    @Nested
    @DisplayName("afterRuns")
    class AfterRuns {

        private final UUID earlier = UUID.randomUUID();
        private final UUID first = UUID.randomUUID();
        private final UUID second = UUID.randomUUID();
        private final ResolutionResults before = ResolutionResults.EMPTY
                .withOutcome(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(earlier), List.of()))
                .withOutcome(StepKind.TAP, StepOutcome.ofObjects(List.of(earlier), List.of()));

        @Test
        @DisplayName("Each kind a run recorded is every run's outcome of it added up")
        void recordedKindsAddUp() {
            ResolutionResults firstRun = before.withOutcome(StepKind.CHOOSE,
                    StepOutcome.ofObjects(List.of(first), List.of(controllerId)));
            ResolutionResults secondRun = before.withOutcome(StepKind.CHOOSE,
                    StepOutcome.ofObjects(List.of(second), List.of(permanentId)));

            ResolutionResults after = ResolutionResults.afterRuns(before, List.of(firstRun, secondRun));

            assertThat(after.outcome(StepKind.CHOOSE).objectIds()).containsExactly(first, second);
            assertThat(after.outcome(StepKind.CHOOSE).playerIds()).containsExactly(controllerId, permanentId);
        }

        @Test
        @DisplayName("A run that recorded no step of a kind adds nothing of what came before the runs")
        void aRunWithoutTheKindAddsNothing() {
            ResolutionResults firstRun = before.withOutcome(StepKind.CHOOSE,
                    StepOutcome.ofObjects(List.of(first), List.of()));

            ResolutionResults after = ResolutionResults.afterRuns(before, List.of(firstRun, before));

            assertThat(after.outcome(StepKind.CHOOSE).objectIds()).containsExactly(first);
        }

        @Test
        @DisplayName("A kind no run recorded is what it was before the runs")
        void unrecordedKindsStay() {
            ResolutionResults firstRun = before.withOutcome(StepKind.CHOOSE,
                    StepOutcome.ofObjects(List.of(first), List.of()));

            ResolutionResults after = ResolutionResults.afterRuns(before, List.of(firstRun));

            assertThat(after.outcome(StepKind.TAP).objectIds()).containsExactly(earlier);
        }

        @Test
        @DisplayName("The runs' departures add up, each removal kind's own")
        void departuresAddUp() {
            DepartureResult firstDeparture = new DepartureResult(first, Zone.GRAVEYARD, controllerId,
                    UUID.randomUUID(), 2, 2, true, false, controllerId);
            DepartureResult secondDeparture = new DepartureResult(second, Zone.GRAVEYARD, controllerId,
                    UUID.randomUUID(), 2, 2, true, false, controllerId);

            ResolutionResults after = ResolutionResults.afterRuns(before, List.of(
                    before.withDestroyDepartures(List.of(firstDeparture)),
                    before.withDestroyDepartures(List.of(secondDeparture))));

            assertThat(after.departures(StepKind.DESTROY)).containsExactly(firstDeparture, secondDeparture);
            assertThat(after.departures()).containsExactly(firstDeparture, secondDeparture);
        }

        @Test
        @DisplayName("No runs leave the results as they were")
        void noRunsChangeNothing() {
            ResolutionResults after = ResolutionResults.afterRuns(before, List.of());

            assertThat(after.outcome(StepKind.CHOOSE).objectIds()).containsExactly(earlier);
        }
    }
}
