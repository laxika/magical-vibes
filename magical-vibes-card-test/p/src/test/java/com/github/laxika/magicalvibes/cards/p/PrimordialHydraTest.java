package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PrimordialHydra.class})
class PrimordialHydraTest extends BaseCardTest {

    @Test
    @DisplayName("Casting with X=4 enters with four +1/+1 counters")
    void entersWithXCounters() {
        harness.setHand(player1, List.of(new PrimordialHydra()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.WHITE, 4); // 4 generic for X

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(4).build());
        harness.passBothPriorities();

        Permanent hydra = findPermanent(player1, "Primordial Hydra");
        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, hydra)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, hydra)).isEqualTo(4);
    }

    @Test
    @DisplayName("Casting with X=0 enters as a 0/0 and dies")
    void entersWithZeroCountersAndDies() {
        harness.setHand(player1, List.of(new PrimordialHydra()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Primordial Hydra");
    }

    @Test
    @DisplayName("Upkeep trigger doubles the +1/+1 counters")
    void upkeepDoublesCounters() {
        Permanent hydra = harness.addToBattlefieldAndReturn(player1, new PrimordialHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve the doubling trigger

        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
        assertThat(gqs.getEffectivePower(gd, hydra)).isEqualTo(6);
    }

    @Test
    @DisplayName("Upkeep trigger does not fire on an opponent's upkeep")
    void doesNotDoubleOnOpponentUpkeep() {
        Permanent hydra = harness.addToBattlefieldAndReturn(player1, new PrimordialHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("No trample below ten +1/+1 counters, trample at ten or more")
    void trampleOnlyAtTenCounters() {
        Permanent hydra = harness.addToBattlefieldAndReturn(player1, new PrimordialHydra());

        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 9);
        assertThat(gqs.hasKeyword(gd, hydra, Keyword.TRAMPLE)).isFalse();

        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 10);
        assertThat(gqs.hasKeyword(gd, hydra, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Doubling uses the counters present when the upkeep trigger resolves")
    void doublesCurrentCountersAtResolution() {
        Permanent hydra = harness.addToBattlefieldAndReturn(player1, new PrimordialHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        harness.passBothPriorities();

        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(10);
        assertThat(gqs.hasKeyword(gd, hydra, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Trample is lost when the +1/+1 counter count falls below ten")
    void losesTrampleBelowThreshold() {
        Permanent hydra = harness.addToBattlefieldAndReturn(player1, new PrimordialHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 10);
        assertThat(gqs.hasKeyword(gd, hydra, Keyword.TRAMPLE)).isTrue();

        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 9);
        hydra.setCounterCount(CounterType.CHARGE, 1);

        assertThat(gqs.hasKeyword(gd, hydra, Keyword.TRAMPLE)).isFalse();
    }
}
