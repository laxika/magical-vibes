package com.github.laxika.magicalvibes.service.combat;

import java.util.Arrays;

/**
 * A maximum-gain flow over a small network of integer-capacity arcs, for weighing attack and blocking requirements
 * (CR 508.1d, 509.1c):
 * flow is pushed along the highest-gain path from source to sink, again and again, until no path adds gain. Paths are
 * found by a queue-based Bellman-Ford, since flow taken back along an arc carries its gain negated; no cycle of positive
 * gain arises, as each augmentation follows a best path.
 *
 * <p>Parallel arcs with falling gains model a gain earned once however much flow passes: an arc of capacity one with
 * the gain beside one of the remaining capacity with none ("a blocker that must block if able obeys that requirement
 * with its first block").
 */
public final class MaxGainFlow {

    /** A capacity no flow in these networks reaches, for arcs whose flow only other arcs bound. */
    public static final int UNBOUNDED = Integer.MAX_VALUE / 4;

    private int nodes;
    private int arcs;
    private int[] head = new int[16];
    private int[] next = new int[32];
    private int[] to = new int[32];
    private int[] capacity = new int[32];
    private int[] gain = new int[32];

    public MaxGainFlow() {
        Arrays.fill(head, -1);
    }

    /** Adds a node and returns its number. */
    public int addNode() {
        if (nodes == head.length) {
            int oldLength = head.length;
            head = Arrays.copyOf(head, oldLength * 2);
            Arrays.fill(head, oldLength, head.length, -1);
        }
        return nodes++;
    }

    /**
     * Adds an arc from {@code from} to {@code into} carrying at most {@code arcCapacity} units, each earning
     * {@code arcGain}, and returns its number for {@link #flowOn}. Arcs without capacity are skipped (number -1).
     */
    public int addArc(int from, int into, int arcCapacity, int arcGain) {
        if (arcCapacity <= 0) {
            return -1;
        }
        int forward = link(from, into, arcCapacity, arcGain);
        link(into, from, 0, -arcGain);
        return forward;
    }

    /** The flow on arc {@code arc} (from {@link #addArc}), 0 for a skipped arc. */
    public int flowOn(int arc) {
        return arc < 0 ? 0 : capacity[arc ^ 1];
    }

    /** Pushes flow from {@code source} to {@code sink} while a path adds gain, and returns the total gain earned. */
    public int maximize(int source, int sink) {
        int total = 0;
        int[] best = new int[nodes];
        int[] via = new int[nodes];
        boolean[] queued = new boolean[nodes];
        // First in, first out around the array: each node is queued at most once at a time.
        int[] queue = new int[nodes];
        while (true) {
            Arrays.fill(best, Integer.MIN_VALUE);
            Arrays.fill(via, -1);
            best[source] = 0;
            int first = 0;
            int waiting = 1;
            queue[0] = source;
            queued[source] = true;
            while (waiting > 0) {
                int node = queue[first];
                first = first + 1 == nodes ? 0 : first + 1;
                waiting--;
                queued[node] = false;
                for (int arc = head[node]; arc >= 0; arc = next[arc]) {
                    if (capacity[arc] > 0 && best[node] + gain[arc] > best[to[arc]]) {
                        best[to[arc]] = best[node] + gain[arc];
                        via[to[arc]] = arc;
                        if (!queued[to[arc]]) {
                            queued[to[arc]] = true;
                            int last = first + waiting;
                            queue[last >= nodes ? last - nodes : last] = to[arc];
                            waiting++;
                        }
                    }
                }
            }
            if (best[sink] == Integer.MIN_VALUE || best[sink] <= 0) {
                return total;
            }
            int amount = UNBOUNDED;
            for (int node = sink; node != source; node = to[via[node] ^ 1]) {
                amount = Math.min(amount, capacity[via[node]]);
            }
            for (int node = sink; node != source; node = to[via[node] ^ 1]) {
                capacity[via[node]] -= amount;
                capacity[via[node] ^ 1] += amount;
            }
            total += amount * best[sink];
        }
    }

    private int link(int from, int into, int arcCapacity, int arcGain) {
        if (arcs == to.length) {
            next = Arrays.copyOf(next, arcs * 2);
            to = Arrays.copyOf(to, arcs * 2);
            capacity = Arrays.copyOf(capacity, arcs * 2);
            gain = Arrays.copyOf(gain, arcs * 2);
        }
        to[arcs] = into;
        capacity[arcs] = arcCapacity;
        gain[arcs] = arcGain;
        next[arcs] = head[from];
        head[from] = arcs;
        return arcs++;
    }
}
