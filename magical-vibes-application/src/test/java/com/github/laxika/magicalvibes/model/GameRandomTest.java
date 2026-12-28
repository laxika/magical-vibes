package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

@DisplayName("A game's random source")
class GameRandomTest {

    private static final int DRAWS = 6_000;
    private static final List<Integer> TWENTY = IntStream.range(0, 20).boxed().toList();

    /** One of each kind of result, in a fixed order. */
    private static List<Object> results(GameRandom random) {
        List<Integer> shuffled = new ArrayList<>(TWENTY);
        random.shuffle(shuffled);
        return List.of(shuffled, random.flipCoin(), random.rollDie(20), random.nextIndex(1_000), random.pick(TWENTY),
                random.pickSome(TWENTY, 5), random.nextSeed());
    }

    @Test
    @DisplayName("The same seed gives the same shuffles, flips, rolls and picks")
    void sameSeedSameResults() {
        assertThat(results(new GameRandom(42))).isEqualTo(results(new GameRandom(42)));
        assertThat(new GameRandom(42).seed()).isEqualTo(42);
    }

    @Test
    @DisplayName("Neighbouring seeds give unrelated shuffles")
    void differentSeedsDiffer() {
        Set<List<Integer>> orders = new HashSet<>();
        for (long seed = 0; seed < 100; seed++) {
            List<Integer> shuffled = new ArrayList<>(TWENTY);
            new GameRandom(seed).shuffle(shuffled);
            orders.add(shuffled);
        }

        assertThat(orders).hasSize(100);
    }

    @Test
    @DisplayName("Unpredictable sources don't share a seed")
    void unpredictableSeedsDiffer() {
        assertThat(GameRandom.unpredictable().seed()).isNotEqualTo(GameRandom.unpredictable().seed());
    }

    @Test
    @DisplayName("Every side of a die comes up about as often as the others, and nothing else does")
    void diceAreFair() {
        GameRandom random = new GameRandom(1);
        int[] counts = new int[7];
        for (int i = 0; i < DRAWS; i++) {
            counts[random.rollDie(6)]++;
        }

        assertThat(counts[0]).isZero();
        assertThat(IntStream.rangeClosed(1, 6).map(side -> counts[side]).boxed().toList())
                .allSatisfy(count -> assertThat(count).isBetween(850, 1_150));
    }

    @Test
    @DisplayName("A coin comes up heads about half the time")
    void coinsAreFair() {
        GameRandom random = new GameRandom(1);

        assertThat(IntStream.range(0, DRAWS).filter(i -> random.flipCoin()).count()).isBetween(2_800L, 3_200L);
    }

    @Test
    @DisplayName("A die without sides can't be rolled")
    void rejectsDieWithoutSides() {
        assertThatIllegalArgumentException().isThrownBy(() -> new GameRandom(1).rollDie(0));
    }

    @Test
    @DisplayName("Every candidate can be picked, and nothing can be picked from none")
    void picksAmongAllCandidates() {
        GameRandom random = new GameRandom(1);
        Set<Integer> picked = new HashSet<>();
        for (int i = 0; i < 1_000; i++) {
            picked.add(random.pick(TWENTY));
        }

        assertThat(picked).containsExactlyInAnyOrderElementsOf(TWENTY);
        assertThatIllegalArgumentException().isThrownBy(() -> random.pick(List.of()));
    }

    @Test
    @DisplayName("Picking several takes different candidates and leaves the list as it was")
    void picksSeveralDifferentOnes() {
        List<Integer> candidates = new ArrayList<>(TWENTY);

        List<Integer> picked = new GameRandom(1).pickSome(candidates, 8);

        assertThat(picked).hasSize(8).doesNotHaveDuplicates().isSubsetOf(TWENTY);
        assertThat(candidates).isEqualTo(TWENTY);
    }

    @Test
    @DisplayName("Picking more than there are takes them all, and picking none or fewer takes nothing")
    void picksAsManyAsThereAre() {
        GameRandom random = new GameRandom(1);

        assertThat(random.pickSome(List.of(1, 2, 3), 10)).containsExactlyInAnyOrder(1, 2, 3);
        assertThat(random.pickSome(List.of(1, 2, 3), 0)).isEmpty();
        assertThat(random.pickSome(List.of(1, 2, 3), -1)).isEmpty();
        assertThat(random.pickSome(List.of(), 1)).isEmpty();
    }

    @Test
    @DisplayName("A copy of the game for the AI can't foresee what the real game will flip or shuffle")
    void simulationCopyHasItsOwnSource() {
        GameData game = newGame();
        game.random = new GameRandom(42);

        GameData copy = game.simulationCopy();

        assertThat(copy.random).isNotSameAs(game.random);
        assertThat(copy.random.seed()).isNotEqualTo(42);
        List<Object> foreseen = results(copy.random);
        assertThat(results(game.random)).isNotEqualTo(foreseen).isEqualTo(results(new GameRandom(42)));
    }

    @Test
    @DisplayName("A restarted turn doesn't repeat the random results of the turn it replaces")
    void restartedTurnDrawsNewResults() {
        GameData game = newGame();
        game.random = new GameRandom(42);
        game.captureTurnStartSnapshot();
        List<Object> before = results(game.random);

        game.restoreTurnStartSnapshot();

        assertThat(results(game.random)).isNotEqualTo(before);
    }

    @Test
    @DisplayName("A restarted game goes on with the same source, so it still follows from the first seed")
    void restartedGameKeepsItsSource() {
        GameData game = newGame();
        GameRandom random = game.random = new GameRandom(42);

        game.restartGame(List.of());

        assertThat(game.random).isSameAs(random);
    }

    private static GameData newGame() {
        return new GameData(UUID.randomUUID(), "game", UUID.randomUUID(), "player");
    }
}
