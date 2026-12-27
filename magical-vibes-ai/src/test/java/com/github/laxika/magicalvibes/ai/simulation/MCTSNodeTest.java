package com.github.laxika.magicalvibes.ai.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class MCTSNodeTest {

    private static final double VISIT_FRACTION = 0.5;
    private static final int MIN_VISITS = 10;
    private static final double STANDARD_ERRORS = 3.0;

    private MCTSNode root;

    @BeforeEach
    void setUp() {
        root = new MCTSNode(null, null, List.of());
    }

    @Test
    @DisplayName("The standard error of a child's mean reward comes from the sample variance of its rewards")
    void standardErrorComesFromSampleVariance() {
        MCTSNode child = childWithRewards(4, 0.4, 0.6);

        // Sample variance 0.04 / 3 over four rewards
        assertThat(child.squaredStandardError()).isCloseTo(0.04 / 3 / 4, within(1e-12));
    }

    @Test
    @DisplayName("A mean reward far ahead of the spread of the rewards settles the decision")
    void clearLeadIsSettled() {
        childWithRewards(20, 0.68, 0.72);
        childWithRewards(20, 0.58, 0.62);

        assertThat(settled()).isTrue();
    }

    @Test
    @DisplayName("A lead within the spread of the rewards does not settle the decision")
    void leadWithinTheNoiseIsNotSettled() {
        childWithRewards(20, 0.5, 0.9);
        childWithRewards(20, 0.4, 0.8);

        assertThat(settled()).isFalse();
    }

    @Test
    @DisplayName("Equal rewards without any spread do not settle the decision")
    void exactTieIsNotSettled() {
        childWithRewards(20, 0.5, 0.5);
        childWithRewards(20, 0.5, 0.5);

        assertThat(settled()).isFalse();
    }

    @Test
    @DisplayName("One close rival keeps the decision open although the others are far behind")
    void oneCloseRivalKeepsTheDecisionOpen() {
        childWithRewards(20, 0.68, 0.72);
        childWithRewards(20, 0.1, 0.12);
        childWithRewards(20, 0.675, 0.715);

        assertThat(settled()).isFalse();
    }

    @Test
    @DisplayName("A child with too few visits keeps the decision open however bad its rewards are")
    void tooFewVisitsKeepTheDecisionOpen() {
        childWithRewards(20, 0.68, 0.72);
        childWithRewards(MIN_VISITS - 2, 0.1, 0.12);

        assertThat(settled()).isFalse();
    }

    @Test
    @DisplayName("An action not tried yet keeps the decision open")
    void untriedActionKeepsTheDecisionOpen() {
        root = new MCTSNode(null, null, List.of(new SimulationAction.PassPriority()));
        childWithRewards(20, 0.68, 0.72);
        childWithRewards(20, 0.58, 0.62);

        assertThat(settled()).isFalse();
    }

    @Test
    @DisplayName("A selection adjustment that cancels the lead in reward keeps the decision open")
    void selectionAdjustmentCountsTowardsTheLead() {
        childWithRewards(20, 0.68, 0.72);
        MCTSNode rival = childWithRewards(20, 0.58, 0.62);
        rival.selectionAdjustment = 0.1;

        assertThat(settled()).isFalse();
    }

    private boolean settled() {
        return root.isBestRewardChildSettled(VISIT_FRACTION, MIN_VISITS, STANDARD_ERRORS);
    }

    /** A child of the root visited {@code visits} times, its rewards alternating between the two given. */
    private MCTSNode childWithRewards(int visits, double first, double second) {
        MCTSNode child = root.addExpandedChild(new SimulationAction.PassPriority(), List.of());
        for (int i = 0; i < visits; i++) {
            child.addReward(i % 2 == 0 ? first : second);
        }
        return child;
    }
}
