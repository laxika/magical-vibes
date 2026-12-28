package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.planar.PlanarDieResult;
import com.github.laxika.magicalvibes.service.planar.PlanarDieRoller;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("scryfall")
@DisplayName("The harness decides random results")
class ForcedRandomResultsTest {

    private GameTestHarness harness;
    private GameData gd;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        gd = harness.getGameData();
    }

    @Test
    @DisplayName("Forced flips and rolls come in the order given, each kind from its own queue")
    void forcedResultsComeInOrder() {
        harness.forceCoinFlips(true, false, false);
        harness.forceDieRolls(20, 1);

        assertThat(gd.random.rollDie(20)).isEqualTo(20);
        assertThat(gd.random.flipCoin()).isTrue();
        assertThat(gd.random.flipCoin()).isFalse();
        assertThat(gd.random.rollDie(4)).isEqualTo(1);
        assertThat(gd.random.flipCoin()).isFalse();
        assertThatCode(harness::assertForcedResultsUsed).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Forced planar die results are what the planar die shows")
    void forcesThePlanarDie() {
        harness.forcePlanarDie(PlanarDieResult.CHAOS, PlanarDieResult.PLANESWALKER, PlanarDieResult.BLANK);

        PlanarDieRoller die = new PlanarDieRoller();
        assertThat(List.of(die.roll(gd), die.roll(gd), die.roll(gd)))
                .containsExactly(PlanarDieResult.CHAOS, PlanarDieResult.PLANESWALKER, PlanarDieResult.BLANK);
    }

    @Test
    @DisplayName("A pick can be named by the object or by its id, and several picks take the forced ones first")
    void forcesPicks() {
        List<Card> cards = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        Permanent permanent = new Permanent(new GrizzlyBears());
        harness.forcePicks(cards.get(2), cards.get(1).getId(), permanent, harness.getPlayer2(), cards.get(3));

        assertThat(gd.random.pickSome(cards, 2)).containsExactly(cards.get(2), cards.get(1));
        assertThat(gd.random.pick(List.of(UUID.randomUUID(), permanent.getId()))).isEqualTo(permanent.getId());
        assertThat(gd.random.pick(gd.orderedPlayerIds)).isEqualTo(harness.getPlayer2().getId());
        assertThat(gd.random.pickSome(cards, 4)).hasSize(4).startsWith(cards.get(3)).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("A forced result that can't happen fails the test")
    void refusesImpossibleResults() {
        harness.forcePicks("something else");
        harness.forceDieRolls(7);

        assertThatThrownBy(() -> gd.random.pick(List.of("a", "b"))).isInstanceOf(AssertionError.class)
                .hasMessageContaining("something else");
        assertThatThrownBy(() -> gd.random.rollDie(6)).isInstanceOf(AssertionError.class).hasMessageContaining("7");
    }

    @Test
    @DisplayName("A forced result nothing asked for fails the test")
    void reportsUnusedResults() {
        harness.forceCoinFlips(true);

        assertThatThrownBy(harness::assertForcedResultsUsed).isInstanceOf(AssertionError.class)
                .hasMessageContaining("coin flips");
    }

    @Test
    @DisplayName("Results that aren't forced follow from the seed the test sets")
    void seedDecidesTheRest() {
        harness.seed(5);
        harness.forceDieRolls(3);

        assertThat(gd.random.rollDie(1_000)).isEqualTo(3);
        GameRandom same = new GameRandom(5);
        assertThat(IntStream.range(0, 20).map(i -> gd.random.rollDie(1_000)).boxed().toList())
                .isEqualTo(IntStream.range(0, 20).map(i -> same.rollDie(1_000)).boxed().toList());
    }

    @Test
    @DisplayName("Forced results stay with the real game: an AI's copy of it doesn't see or use them")
    void copiesDontSeeForcedResults() {
        harness.forceDieRolls(1_000_000);

        GameRandom copied = gd.simulationCopy().random;

        assertThat(copied.getClass()).isEqualTo(GameRandom.class);
        assertThat(gd.random.rollDie(1_000_000)).isEqualTo(1_000_000);
    }
}
