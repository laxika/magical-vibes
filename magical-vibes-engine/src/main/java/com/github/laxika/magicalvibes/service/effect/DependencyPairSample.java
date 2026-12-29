package com.github.laxika.magicalvibes.service.effect;

/**
 * Which ordered pairs of a layer's effect instances the check of the dependency pruning
 * ({@code -DverifyLayerDependencyPruning=true}) trial-applies. A layer with few instances has every pair checked. A
 * layer with many has an evenly spread sample checked, because the pairs grow with the square of the instances: one
 * resolution that takes two keywords from each of 25 permanents floats 50 instances, and four of them make 40,000 pairs.
 * The sample depends only on the number of instances, so a failure shows again on the same board.
 *
 * @param instances the number of instances in the layer
 * @param stride    every how many pairs one is checked
 */
record DependencyPairSample(int instances, long stride) {

    /** The most pairs checked for one layer of one pass, which is every pair of 32 instances. */
    static final int MAX_PAIRS = 1024;

    static DependencyPairSample of(int instances) {
        long pairs = (long) instances * instances;
        long stride = Math.ceilDiv(pairs, MAX_PAIRS);
        // A stride that shares a factor with the row length would leave some instances out of every pair.
        while (greatestCommonDivisor(stride, instances) > 1) {
            stride++;
        }
        return new DependencyPairSample(instances, stride);
    }

    /** Whether the pair of the instances at these two positions of the layer's order is checked. */
    boolean contains(int dependent, int dependency) {
        return ((long) dependent * instances + dependency) % stride == 0;
    }

    private static long greatestCommonDivisor(long a, long b) {
        return b == 0 ? a : greatestCommonDivisor(b, a % b);
    }
}
