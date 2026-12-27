package com.github.laxika.magicalvibes.service.combat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("MaxGainFlow")
class MaxGainFlowTest {

    @Test
    @DisplayName("Flow already sent is rerouted when another assignment earns more")
    void reroutesEarlierFlow() {
        MaxGainFlow flow = new MaxGainFlow();
        int source = flow.addNode();
        int sink = flow.addNode();
        int first = flow.addNode();
        int second = flow.addNode();
        int left = flow.addNode();
        int right = flow.addNode();
        flow.addArc(source, first, 1, 0);
        flow.addArc(source, second, 1, 0);
        int firstLeft = flow.addArc(first, left, 1, 5);
        int firstRight = flow.addArc(first, right, 1, 4);
        int secondLeft = flow.addArc(second, left, 1, 4);
        flow.addArc(left, sink, 1, 0);
        flow.addArc(right, sink, 1, 0);

        assertThat(flow.maximize(source, sink)).isEqualTo(8);
        assertThat(flow.flowOn(firstLeft)).isZero();
        assertThat(flow.flowOn(firstRight)).isEqualTo(1);
        assertThat(flow.flowOn(secondLeft)).isEqualTo(1);
    }

    @Test
    @DisplayName("A path that adds no gain carries no flow, and an arc without capacity is skipped")
    void sendsNothingWithoutGain() {
        MaxGainFlow flow = new MaxGainFlow();
        int source = flow.addNode();
        int sink = flow.addNode();
        int worthless = flow.addArc(source, sink, 3, 0);
        int skipped = flow.addArc(source, sink, 0, 7);

        assertThat(flow.maximize(source, sink)).isZero();
        assertThat(flow.flowOn(worthless)).isZero();
        assertThat(skipped).isEqualTo(-1);
        assertThat(flow.flowOn(skipped)).isZero();
    }

    @Test
    @DisplayName("On random small assignments the flow earns exactly what the best assignment does")
    void earnsWhatTheBestAssignmentDoes() {
        Random random = new Random(509);
        for (int board = 0; board < 500; board++) {
            int[][] gains = new int[1 + random.nextInt(5)][1 + random.nextInt(5)];
            int[] room = new int[gains[0].length];
            for (int target = 0; target < room.length; target++) {
                room[target] = 1 + random.nextInt(2);
                for (int[] row : gains) {
                    row[target] = random.nextInt(10);
                }
            }
            MaxGainFlow flow = new MaxGainFlow();
            int source = flow.addNode();
            int sink = flow.addNode();
            int[] targets = new int[room.length];
            for (int target = 0; target < room.length; target++) {
                targets[target] = flow.addNode();
                flow.addArc(targets[target], sink, room[target], 0);
            }
            int[][] arcs = new int[gains.length][room.length];
            for (int row = 0; row < gains.length; row++) {
                int node = flow.addNode();
                flow.addArc(source, node, 1, 0);
                for (int target = 0; target < room.length; target++) {
                    arcs[row][target] = flow.addArc(node, targets[target], 1, gains[row][target]);
                }
            }

            int earned = flow.maximize(source, sink);

            int onArcs = 0;
            for (int row = 0; row < gains.length; row++) {
                for (int target = 0; target < room.length; target++) {
                    onArcs += flow.flowOn(arcs[row][target]) * gains[row][target];
                }
            }
            assertThat(earned).as("board %d", board).isEqualTo(bestAssignment(gains, room.clone(), 0)).isEqualTo(onArcs);
        }
    }

    private static int bestAssignment(int[][] gains, int[] room, int row) {
        if (row == gains.length) {
            return 0;
        }
        int best = bestAssignment(gains, room, row + 1);
        for (int target = 0; target < room.length; target++) {
            if (room[target] > 0) {
                room[target]--;
                best = Math.max(best, gains[row][target] + bestAssignment(gains, room, row + 1));
                room[target]++;
            }
        }
        return best;
    }
}
