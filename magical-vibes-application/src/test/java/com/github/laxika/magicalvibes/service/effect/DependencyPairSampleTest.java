package com.github.laxika.magicalvibes.service.effect;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class DependencyPairSampleTest {

    @ParameterizedTest
    @ValueSource(ints = {2, 12, 31, 32})
    @DisplayName("Every pair is checked on a layer with few instances")
    void checksEveryPairOfFewInstances(int instances) {
        assertThat(sampledPairs(instances)).isEqualTo((long) instances * instances);
    }

    @ParameterizedTest
    @ValueSource(ints = {33, 50, 64, 200, 210, 300, 1024})
    @DisplayName("On a layer with many instances the checked pairs are bounded and involve every instance")
    void boundsThePairsOfManyInstances(int instances) {
        DependencyPairSample sample = DependencyPairSample.of(instances);
        Set<Integer> dependents = new HashSet<>();
        Set<Integer> dependencies = new HashSet<>();
        for (int dependent = 0; dependent < instances; dependent++) {
            for (int dependency = 0; dependency < instances; dependency++) {
                if (sample.contains(dependent, dependency)) {
                    dependents.add(dependent);
                    dependencies.add(dependency);
                }
            }
        }

        assertThat(sampledPairs(instances)).isBetween(1L, (long) DependencyPairSample.MAX_PAIRS);
        assertThat(dependencies).hasSizeGreaterThan(instances / 2);
        assertThat(dependents).hasSizeGreaterThan(instances / 2);
    }

    @Test
    @DisplayName("The same number of instances always has the same pairs checked")
    void isRepeatable() {
        assertThat(DependencyPairSample.of(200)).isEqualTo(DependencyPairSample.of(200));
    }

    private static long sampledPairs(int instances) {
        DependencyPairSample sample = DependencyPairSample.of(instances);
        return IntStream.range(0, instances).mapToLong(dependent -> IntStream.range(0, instances)
                .filter(dependency -> sample.contains(dependent, dependency)).count()).sum();
    }
}
