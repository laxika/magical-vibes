package com.github.laxika.magicalvibes.model;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

/**
 * Decides how to pay a mana cost's symbols with the mana available to a payment, exactly: a cost is payable
 * when some assignment of mana to symbols exists, however the mana is spread over colors, restrictions and
 * spending permissions. The assignment is a flow from mana {@link Supply supplies} to symbol nodes:
 * <pre>
 *   source -> plain hub -> one node per color -> plain unit kinds  \
 *   source -> restricted supplies ------------------------------------> symbols -> sink
 * </pre>
 * The plain hub and color nodes carry the pool's caps ({@link ManaPool#getTotal()} and
 * {@link ManaPool#get(ManaColor)}), which an AI planning pool lowers below the raw unit counts. Feasibility is a
 * maximum flow; a payment uses a minimum-cost flow, so the cheapest assignment by the supplies' ranks and the
 * edges' preferences is spent.
 */
final class ManaPaymentSolver {

    private static final int INF = Integer.MAX_VALUE / 4;
    private static final int COLOR_COUNT = ManaColor.values().length;

    /** Symbol slot of the generic symbol in {@link Plan#used}. */
    static final int GENERIC = COLOR_COUNT;
    /** Symbol slot of the {S} symbol. */
    static final int SNOW = COLOR_COUNT + 1;
    /** Symbol slot of the legendary-source symbol. */
    static final int LEGENDARY = COLOR_COUNT + 2;
    /** First symbol slot of the color-restricted X symbols, one per color. */
    static final int X_FIRST = COLOR_COUNT + 3;
    /** First symbol slot of the color hybrid groups. */
    static final int HYBRID_FIRST = X_FIRST + COLOR_COUNT;

    private ManaPaymentSolver() {
    }

    /** Which symbols a supply can pay. */
    enum Scope {
        /** Every symbol its color (or a spending permission) allows. */
        ANY,
        /** Only colored and {C} symbols, never generic mana, X, {S} or a legendary-source symbol (Jegantha's mana). */
        COLORED_SYMBOLS
    }

    /**
     * Mana of one kind available to a payment.
     *
     * @param color     its color
     * @param amount    how much of it there is
     * @param plain     whether it is unrestricted unit mana in the pool, which the pool's caps limit
     * @param snow      whether a snow source produced it
     * @param legendary whether a legendary source produced it
     * @param scope     which symbols it can pay
     * @param rank      the spend preference: lower ranks are spent first
     * @param units     for plain mana, the pool units this supply stands for
     * @param spend     for restricted mana, spends the given amount of it from the pool
     */
    record Supply(ManaColor color, int amount, boolean plain, boolean snow, boolean legendary, Scope scope,
                  int rank, Predicate<ManaUnit> units, IntConsumer spend) {
    }

    /**
     * Hybrid symbols of one color set ({W/U}), paid with one mana of any of the colors.
     *
     * @param colors the colors that pay it
     * @param count  how many such symbols the cost has
     */
    record HybridGroup(Set<ManaColor> colors, int count) {
    }

    /**
     * The symbols to pay.
     *
     * @param pips          colored and {C} symbols by {@link ManaColor#ordinal()}
     * @param hybrids       color hybrid symbols
     * @param generic       generic mana, X included when X isn't color-restricted
     * @param x             color-restricted X mana
     * @param xColors       the colors that may pay {@code x}
     * @param xEachColorOnce whether each of {@code xColors} pays at most one of {@code x}
     * @param snow          {S} symbols
     * @param legendary     symbols payable only with mana from a legendary source
     */
    record Demand(int[] pips, List<HybridGroup> hybrids, int generic, int x, Set<ManaColor> xColors,
                  boolean xEachColorOnce, int snow, int legendary) {

        int total() {
            int total = generic + x + snow + legendary;
            for (int pip : pips) {
                total += pip;
            }
            for (HybridGroup hybrid : hybrids) {
                total += hybrid.count();
            }
            return total;
        }
    }

    /**
     * Ways mana may be spent other than as its own color (CR 609.4b): they change only which symbols it pays,
     * never what mana was spent.
     *
     * @param whiteAsRed                  white mana may pay red symbols
     * @param whiteAsAnyColorOtherColorless white mana pays any color and every other mana only as colorless
     * @param whiteAsAnyColor             white mana pays any color
     * @param anyAsAnyColor               every mana pays any color
     * @param snowAsAnyColor              snow mana pays any color
     * @param blueAsAnyColor              blue mana pays any color
     * @param anyType                     every mana pays every symbol, {C} included (CR 118.14)
     */
    record Permissions(boolean whiteAsRed, boolean whiteAsAnyColorOtherColorless, boolean whiteAsAnyColor,
                       boolean anyAsAnyColor, boolean snowAsAnyColor, boolean blueAsAnyColor, boolean anyType) {

        static final Permissions NONE = new Permissions(false, false, false, false, false, false, false);

        boolean isNone() {
            return !whiteAsRed && !whiteAsAnyColorOtherColorless && !whiteAsAnyColor && !anyAsAnyColor
                    && !snowAsAnyColor && !blueAsAnyColor && !anyType;
        }

        /** Whether mana of {@code color} (snow when {@code snow}) may pay a {@code target} symbol. */
        boolean canPayAs(ManaColor color, boolean snow, ManaColor target) {
            if (anyType) {
                return true;
            }
            if (anyAsAnyColor) {
                return target != ManaColor.COLORLESS || color == ManaColor.COLORLESS;
            }
            if (whiteAsAnyColorOtherColorless) {
                return color == ManaColor.WHITE ? target != ManaColor.COLORLESS : target == ManaColor.COLORLESS;
            }
            if (color == target) {
                return true;
            }
            if (target == ManaColor.COLORLESS) {
                return false;
            }
            return whiteAsAnyColor && color == ManaColor.WHITE
                    || whiteAsRed && color == ManaColor.WHITE && target == ManaColor.RED
                    || snowAsAnyColor && snow
                    || blueAsAnyColor && color == ManaColor.BLUE;
        }

        /** Whether mana of {@code color} pays generic costs as colorless mana rather than as its color. */
        boolean paysGenericAsColorless(ManaColor color) {
            return color == ManaColor.COLORLESS || whiteAsAnyColorOtherColorless && color != ManaColor.WHITE;
        }
    }

    /**
     * An assignment of supplies to symbols.
     *
     * @param used how much of each supply pays each symbol slot: pips by color ordinal, then {@link #GENERIC},
     *             {@link #SNOW}, {@link #LEGENDARY}, {@link #X_FIRST} + color ordinal, {@link #HYBRID_FIRST} +
     *             hybrid group index
     */
    record Plan(int[][] used) {

        int total(int supply) {
            int total = 0;
            for (int amount : used[supply]) {
                total += amount;
            }
            return total;
        }
    }

    /**
     * Whether {@code demand} can be paid.
     *
     * @param hubCap    the most plain mana that may be spent in all
     * @param colorCaps the most plain mana of each color that may be spent, by color ordinal
     */
    static boolean feasible(List<Supply> supplies, int hubCap, int[] colorCaps, Demand demand,
                            Permissions permissions) {
        int needed = demand.total();
        if (needed == 0) {
            return true;
        }
        if (demand.hybrids().isEmpty() && demand.x() == 0 && demand.snow() == 0 && demand.legendary() == 0
                && permissions.isNone() && allPlainAnyScope(supplies)) {
            return feasiblePlainOnly(supplies, hubCap, colorCaps, demand);
        }
        Network network = build(supplies, hubCap, colorCaps, demand, permissions, false);
        return network.maxFlow(needed) == needed;
    }

    /** The cheapest assignment paying {@code demand}, or {@code null} when it can't be paid. */
    static Plan solve(List<Supply> supplies, int hubCap, int[] colorCaps, Demand demand, Permissions permissions) {
        int needed = demand.total();
        Network network = build(supplies, hubCap, colorCaps, demand, permissions, true);
        if (needed > 0 && network.minCostFlow(needed) != needed) {
            return null;
        }
        int symbolSlots = HYBRID_FIRST + demand.hybrids().size();
        int[][] used = new int[supplies.size()][symbolSlots];
        for (int s = 0; s < supplies.size(); s++) {
            for (int slot = 0; slot < symbolSlots; slot++) {
                int edge = network.supplyEdges[s][slot];
                if (edge >= 0) {
                    used[s][slot] = network.flow(edge);
                }
            }
        }
        return new Plan(used);
    }

    private static boolean allPlainAnyScope(List<Supply> supplies) {
        for (Supply supply : supplies) {
            if (!supply.plain() || supply.scope() != Scope.ANY) {
                return false;
            }
        }
        return true;
    }

    /** Closed form for plain mana paying its own color and generic only. */
    private static boolean feasiblePlainOnly(List<Supply> supplies, int hubCap, int[] colorCaps, Demand demand) {
        int[] available = new int[COLOR_COUNT];
        for (Supply supply : supplies) {
            available[supply.color().ordinal()] += supply.amount();
        }
        int pipTotal = 0;
        int spareForGeneric = 0;
        for (int c = 0; c < COLOR_COUNT; c++) {
            int usable = Math.min(available[c], colorCaps[c]);
            if (usable < demand.pips()[c]) {
                return false;
            }
            pipTotal += demand.pips()[c];
            spareForGeneric += usable - demand.pips()[c];
        }
        if (pipTotal > hubCap) {
            return false;
        }
        return Math.min(spareForGeneric, hubCap - pipTotal) >= demand.generic();
    }

    private static Network build(List<Supply> supplies, int hubCap, int[] colorCaps, Demand demand,
                                 Permissions permissions, boolean withCosts) {
        int hybridCount = demand.hybrids().size();
        int symbolSlots = HYBRID_FIRST + hybridCount;
        int source = 0;
        int sink = 1;
        int hub = 2;
        int colorBase = 3;
        int supplyBase = colorBase + COLOR_COUNT;
        int symbolBase = supplyBase + supplies.size();
        int xNode = symbolBase + symbolSlots;
        Network network = new Network(xNode + 1, supplies.size(), symbolSlots);

        network.addEdge(source, hub, hubCap, 0);
        for (int c = 0; c < COLOR_COUNT; c++) {
            network.addEdge(hub, colorBase + c, colorCaps[c], 0);
        }
        for (int c = 0; c < COLOR_COUNT; c++) {
            if (demand.pips()[c] > 0) {
                network.addEdge(symbolBase + c, sink, demand.pips()[c], 0);
            }
        }
        if (demand.generic() > 0) {
            network.addEdge(symbolBase + GENERIC, sink, demand.generic(), 0);
        }
        if (demand.snow() > 0) {
            network.addEdge(symbolBase + SNOW, sink, demand.snow(), 0);
        }
        if (demand.legendary() > 0) {
            network.addEdge(symbolBase + LEGENDARY, sink, demand.legendary(), 0);
        }
        if (demand.x() > 0) {
            for (ManaColor color : demand.xColors()) {
                network.addEdge(symbolBase + X_FIRST + color.ordinal(), xNode,
                        demand.xEachColorOnce() ? 1 : INF, 0);
            }
            network.addEdge(xNode, sink, demand.x(), 0);
        }
        for (int h = 0; h < hybridCount; h++) {
            network.addEdge(symbolBase + HYBRID_FIRST + h, sink, demand.hybrids().get(h).count(), 0);
        }

        for (int s = 0; s < supplies.size(); s++) {
            Supply supply = supplies.get(s);
            int node = supplyBase + s;
            int supplyCost = withCosts ? supply.rank() * RANK_STEP : 0;
            if (supply.plain()) {
                network.addEdge(colorBase + supply.color().ordinal(), node, supply.amount(), supplyCost);
            } else {
                network.addEdge(source, node, supply.amount(), supplyCost);
            }
            for (int c = 0; c < COLOR_COUNT; c++) {
                ManaColor target = ManaColor.values()[c];
                if (demand.pips()[c] > 0 && permissions.canPayAs(supply.color(), supply.snow(), target)) {
                    network.addSupplyEdge(s, c, node, symbolBase + c,
                            withCosts ? permissionCost(supply, target) : 0);
                }
            }
            for (int h = 0; h < hybridCount; h++) {
                int best = -1;
                for (ManaColor target : demand.hybrids().get(h).colors()) {
                    if (permissions.canPayAs(supply.color(), supply.snow(), target)) {
                        int cost = permissionCost(supply, target);
                        best = best < 0 ? cost : Math.min(best, cost);
                    }
                }
                if (best >= 0) {
                    network.addSupplyEdge(s, HYBRID_FIRST + h, node, symbolBase + HYBRID_FIRST + h,
                            withCosts ? best : 0);
                }
            }
            if (supply.scope() == Scope.ANY) {
                if (demand.generic() > 0) {
                    network.addSupplyEdge(s, GENERIC, node, symbolBase + GENERIC,
                            withCosts && !permissions.paysGenericAsColorless(supply.color()) ? 1 : 0);
                }
                if (demand.x() > 0) {
                    for (ManaColor target : demand.xColors()) {
                        if (permissions.canPayAs(supply.color(), supply.snow(), target)) {
                            network.addSupplyEdge(s, X_FIRST + target.ordinal(), node,
                                    symbolBase + X_FIRST + target.ordinal(),
                                    withCosts ? permissionCost(supply, target) + target.ordinal() : 0);
                        }
                    }
                }
            }
            if (demand.snow() > 0 && supply.snow() && supply.scope() == Scope.ANY) {
                network.addSupplyEdge(s, SNOW, node, symbolBase + SNOW, 0);
            }
            if (demand.legendary() > 0 && supply.legendary() && supply.scope() == Scope.ANY) {
                network.addSupplyEdge(s, LEGENDARY, node, symbolBase + LEGENDARY, 0);
            }
        }
        network.source = source;
        network.sink = sink;
        return network;
    }

    /**
     * The cost of one rank of supply preference: larger than any symbol edge's cost, so a supply's rank always
     * outweighs which symbol it pays.
     */
    private static final int RANK_STEP = 32;

    /**
     * Paying with mana's own color is preferred over paying with it under a spending permission; among mana
     * paying under a permission, colors earlier in {@link ManaColor} order go first. X edges add their target
     * color's position, so X takes colors earlier in {@link ManaColor} order (black before red for Soul Burn).
     */
    private static int permissionCost(Supply supply, ManaColor target) {
        return supply.color() == target ? 0 : 4 + supply.color().ordinal();
    }

    /** A small flow network: augmenting-path maximum flow and successive-shortest-path minimum-cost flow. */
    private static final class Network {

        private final int nodes;
        private int[] head;
        private int[] next = new int[64];
        private int[] to = new int[64];
        private int[] capacity = new int[64];
        private int[] originalCapacity = new int[64];
        private int[] cost = new int[64];
        private int edges;
        private final int[][] supplyEdges;
        private int source;
        private int sink;

        Network(int nodes, int supplyCount, int symbolSlots) {
            this.nodes = nodes;
            this.head = new int[nodes];
            Arrays.fill(head, -1);
            this.supplyEdges = new int[supplyCount][symbolSlots];
            for (int[] row : supplyEdges) {
                Arrays.fill(row, -1);
            }
        }

        void addSupplyEdge(int supply, int slot, int from, int target, int edgeCost) {
            supplyEdges[supply][slot] = addEdge(from, target, INF, edgeCost);
        }

        int addEdge(int from, int target, int edgeCapacity, int edgeCost) {
            if (edgeCapacity <= 0) {
                return -1;
            }
            ensureCapacity(edges + 2);
            int forward = edges;
            link(from, target, edgeCapacity, edgeCost);
            link(target, from, 0, -edgeCost);
            return forward;
        }

        private void link(int from, int target, int edgeCapacity, int edgeCost) {
            to[edges] = target;
            capacity[edges] = edgeCapacity;
            originalCapacity[edges] = edgeCapacity;
            cost[edges] = edgeCost;
            next[edges] = head[from];
            head[from] = edges;
            edges++;
        }

        private void ensureCapacity(int size) {
            if (size <= to.length) {
                return;
            }
            int grown = Math.max(size, to.length * 2);
            next = Arrays.copyOf(next, grown);
            to = Arrays.copyOf(to, grown);
            capacity = Arrays.copyOf(capacity, grown);
            originalCapacity = Arrays.copyOf(originalCapacity, grown);
            cost = Arrays.copyOf(cost, grown);
        }

        int flow(int edge) {
            return originalCapacity[edge] - capacity[edge];
        }

        /** Pushes up to {@code limit} units from source to sink along shortest augmenting paths. */
        int maxFlow(int limit) {
            int total = 0;
            int[] parentEdge = new int[nodes];
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            while (total < limit) {
                Arrays.fill(parentEdge, -1);
                parentEdge[source] = -2;
                queue.clear();
                queue.add(source);
                while (!queue.isEmpty() && parentEdge[sink] == -1) {
                    int node = queue.poll();
                    for (int e = head[node]; e >= 0; e = next[e]) {
                        if (capacity[e] > 0 && parentEdge[to[e]] == -1) {
                            parentEdge[to[e]] = e;
                            queue.add(to[e]);
                        }
                    }
                }
                if (parentEdge[sink] == -1) {
                    break;
                }
                total += augment(parentEdge, limit - total);
            }
            return total;
        }

        /** Pushes up to {@code limit} units along cheapest augmenting paths (Bellman-Ford queue). */
        int minCostFlow(int limit) {
            int total = 0;
            int[] distance = new int[nodes];
            int[] parentEdge = new int[nodes];
            boolean[] queued = new boolean[nodes];
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            while (total < limit) {
                Arrays.fill(distance, INF);
                Arrays.fill(parentEdge, -1);
                distance[source] = 0;
                queue.clear();
                queue.add(source);
                queued[source] = true;
                while (!queue.isEmpty()) {
                    int node = queue.poll();
                    queued[node] = false;
                    for (int e = head[node]; e >= 0; e = next[e]) {
                        if (capacity[e] > 0 && distance[node] + cost[e] < distance[to[e]]) {
                            distance[to[e]] = distance[node] + cost[e];
                            parentEdge[to[e]] = e;
                            if (!queued[to[e]]) {
                                queued[to[e]] = true;
                                queue.add(to[e]);
                            }
                        }
                    }
                }
                if (distance[sink] == INF) {
                    break;
                }
                total += augment(parentEdge, limit - total);
            }
            return total;
        }

        private int augment(int[] parentEdge, int limit) {
            int bottleneck = limit;
            for (int node = sink; node != source; node = to[parentEdge[node] ^ 1]) {
                bottleneck = Math.min(bottleneck, capacity[parentEdge[node]]);
            }
            for (int node = sink; node != source; node = to[parentEdge[node] ^ 1]) {
                capacity[parentEdge[node]] -= bottleneck;
                capacity[parentEdge[node] ^ 1] += bottleneck;
            }
            return bottleneck;
        }
    }
}
