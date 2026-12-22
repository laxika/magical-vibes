package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CorpsejackMenace;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.p.PrakhataPillarBug;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AetherbornMarauder.class, AnimationModule.class, CorpsejackMenace.class, Forest.class,
        HardenedScales.class, PrakhataPillarBug.class})
class AetherbornMarauderTest extends BaseCardTest {

    @Test
    @DisplayName("Moves chosen +1/+1 counters from any other permanents you control")
    void movesCountersFromMultipleControlledPermanents() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new PrakhataPillarBug());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new PrakhataPillarBug());
        land.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        opposingCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);

        cast();
        harness.handleListChoice(player1, "2");
        harness.handleListChoice(player1, "1");

        Permanent marauder = findPermanent(player1, "Aetherborn Marauder");
        assertThat(marauder.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(opposingCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Moving zero counters leaves the other permanent unchanged")
    void mayMoveZeroCounters() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        land.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        cast();
        harness.handleListChoice(player1, "0");

        Permanent marauder = findPermanent(player1, "Aetherborn Marauder");
        assertThat(marauder.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(harness.getGameData().interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Moves nothing once Aetherborn Marauder has left the battlefield (CR 122.5)")
    void movesNothingWhenMarauderHasLeft() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        land.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(player1, List.of(new AetherbornMarauder()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        Permanent marauder = findPermanent(player1, "Aetherborn Marauder");
        gd.playerBattlefields.get(player1.getId()).remove(marauder);

        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    private void cast() {
        harness.setHand(player1, List.of(new AetherbornMarauder()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Moving counters from multiple permanents is one counter-placement event")
    void movesCountersSimultaneously() {
        harness.addToBattlefield(player1, new AnimationModule());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new PrakhataPillarBug());
        land.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        cast();
        harness.handleListChoice(player1, "2");
        harness.handleListChoice(player1, "1");
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, true);
            resolveAllTriggers();
        }

        assertThat(countPermanents(player1, "Servo")).isEqualTo(1);
        assertThat(findPermanent(player1, "Aetherborn Marauder")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("A damaged creature dies when moving its counter makes the damage lethal")
    void damagedCreatureDiesAfterLosingItsCounter() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new PrakhataPillarBug());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        creature.setMarkedDamage(3);

        cast();
        harness.handleListChoice(player1, "1");

        harness.assertNotOnBattlefield(player1, "Prakhata Pillar-Bug");
        harness.assertInGraveyard(player1, "Prakhata Pillar-Bug");
        assertThat(findPermanent(player1, "Aetherborn Marauder")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Controller chooses the order of Corpsejack Menace and Hardened Scales for the moved counters")
    void controllerOrdersReplacementsOfMovedCounters() {
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        land.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        cast();
        harness.handleListChoice(player1, "1");

        Permanent marauder = findPermanent(player1, "Aetherborn Marauder");
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(marauder.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        // The options are numbered in battlefield order: Hardened Scales is the second.
        harness.handleListChoice(player1, "2");

        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(marauder.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Resolves without a choice when no other permanent has +1/+1 counters")
    void ignoresOtherCounterTypes() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        land.setCounterCount(CounterType.CHARGE, 2);

        cast();

        assertThat(findPermanent(player1, "Aetherborn Marauder")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(land.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
