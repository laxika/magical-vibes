package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.m.MoonlitMeditation;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.d.DivineVisitation;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FractalAnomaly.class, DoublingSeason.class, DivineVisitation.class, GrizzlyBears.class,
        MoonlitMeditation.class})
class FractalAnomalyTest extends BaseCardTest {

    @Test
    @DisplayName("Counts actual draws made before resolution and does not resize the token afterward")
    void countsDrawsAtResolution() {
        harness.setLibrary(player1, List.of(new FractalAnomaly(), new FractalAnomaly(), new FractalAnomaly()));
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.castFromHand(player1, new FractalAnomaly(), "{U}");
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.passBothPriorities();

        Permanent fractal = findPermanent(player1, "Fractal");
        assertThat(fractal.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(fractal.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Creates a Fractal with +1/+1 counters equal to cards drawn this turn")
    void createsFractalWithCounters() {
        LibraryHistoryFixtures.drew(gd, player1.getId(), 3);

        harness.castFromHand(player1, new FractalAnomaly(), "{U}");
        harness.passBothPriorities();

        Permanent fractal = findPermanent(player1, "Fractal");
        assertThat(fractal.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, fractal)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, fractal)).isEqualTo(3);
    }

    @Test
    @DisplayName("With no cards drawn, the 0/0 Fractal dies to state-based actions")
    void zeroCountersFractalDies() {
        LibraryHistoryFixtures.drew(gd, player1.getId(), 0);

        harness.castFromHand(player1, new FractalAnomaly(), "{U}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Fractal");
    }

    @Test
    @DisplayName("Uses the spell controller's draws even on an opponent's turn")
    void usesControllersDrawCount() {
        LibraryHistoryFixtures.drew(gd, player1.getId(), 5);
        LibraryHistoryFixtures.drew(gd, player2.getId(), 1);

        harness.castFromHand(player2, new FractalAnomaly(), "{U}");
        harness.passBothPriorities();

        assertThat(findPermanent(player2, "Fractal").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);
        harness.assertNotOnBattlefield(player1, "Fractal");
    }

    @Test
    @DisplayName("Puts counters on every token created with Doubling Season")
    void putsCountersOnEveryDoubledToken() {
        harness.addToBattlefield(player1, new DoublingSeason());
        LibraryHistoryFixtures.drew(gd, player1.getId(), 3);

        harness.castFromHand(player1, new FractalAnomaly(), "{U}");
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Fractal")).hasSize(2).allSatisfy(fractal -> {
            assertThat(fractal.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
            assertThat(gqs.getEffectivePower(gd, fractal)).isEqualTo(6);
            assertThat(gqs.getEffectiveToughness(gd, fractal)).isEqualTo(6);
        });
    }

    @Test
    @DisplayName("A second casting puts counters only on its newly created token")
    void leavesEarlierFractalUnchanged() {
        LibraryHistoryFixtures.drew(gd, player1.getId(), 1);
        harness.castFromHand(player1, new FractalAnomaly(), "{U}");
        harness.passBothPriorities();
        Permanent earlier = findPermanent(player1, "Fractal");

        LibraryHistoryFixtures.drew(gd, player1.getId(), 2);
        harness.castFromHand(player1, new FractalAnomaly(), "{U}");
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Fractal")).hasSize(2);
        assertThat(earlier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(findPermanents(player1, "Fractal")).filteredOn(p -> p != earlier)
                .singleElement().satisfies(fractal ->
                        assertThat(fractal.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3));
    }

    @Test
    @DisplayName("The token a replacement creates instead gets the counters")
    void replacedTokenGetsTheCounters() {
        harness.addToBattlefield(player1, new DivineVisitation());
        LibraryHistoryFixtures.drew(gd, player1.getId(), 3);

        harness.castFromHand(player1, new FractalAnomaly(), "{U}");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Angel").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Creating the Fractal as the first tokens of the turn is offered to be replaced, and the copy gets the counters")
    void firstTokenReplacementIsOffered() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent meditation = harness.addToBattlefieldAndReturn(player1, new MoonlitMeditation());
        meditation.setAttachedTo(bears.getId());
        harness.setLibrary(player1, List.of(new FractalAnomaly()));
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        harness.castFromHand(player1, new FractalAnomaly(), "{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Fractal");
        assertThat(findPermanents(player1, "Grizzly Bears")).filteredOn(token -> token.getCard().isToken())
                .singleElement().satisfies(token ->
                        assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }
}
