package com.github.laxika.magicalvibes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The seeds of new games")
class GameSeedsTest {

    private static List<Long> seeds(MockEnvironment environment) {
        GameSeeds seeds = new GameSeeds(environment);
        return Stream.generate(() -> seeds.newGameRandom().seed()).limit(5).toList();
    }

    private static MockEnvironment configured(String seed) {
        return new MockEnvironment().withProperty(GameSeeds.PROPERTY, seed);
    }

    @Test
    @DisplayName("The first game gets the configured seed itself, and later games other seeds")
    void firstGameGetsTheConfiguredSeed() {
        assertThat(seeds(configured("42"))).startsWith(42L).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("Two servers with the same configured seed give the same seeds to their games")
    void configuredSeedsRepeat() {
        assertThat(seeds(configured("-7"))).isEqualTo(seeds(configured("-7")));
    }

    @Test
    @DisplayName("Without a configured seed, or with an empty one, seeds don't repeat")
    void unconfiguredSeedsAreUnpredictable() {
        assertThat(seeds(new MockEnvironment())).doesNotHaveDuplicates().doesNotContainAnyElementsOf(
                seeds(new MockEnvironment()));
        assertThat(seeds(configured(""))).doesNotHaveDuplicates().doesNotContainAnyElementsOf(seeds(configured("")));
    }
}
