package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArmorcraftJudge.class, GrizzlyBears.class, Forest.class})
class ArmorcraftJudgeTest extends BaseCardTest {

    @Test
    @DisplayName("Draws a card for each creature you control with a +1/+1 counter when it enters")
    void entersAndDrawsForEachMatchingCreatureYouControl() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        first.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        second.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        opponentCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of(new ArmorcraftJudge()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        int handBeforeTrigger = gd.playerHands.get(player1.getId()).size();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBeforeTrigger + 2);
    }

    @Test
    @DisplayName("Ignores creatures without +1/+1 counters, noncreatures and opponents' creatures")
    void ignoresCreaturesWithoutPlusOneCountersNoncreaturesAndOpponents() {
        Permanent matching = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        matching.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent withoutCounter = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        withoutCounter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        Permanent noncreature = harness.addToBattlefieldAndReturn(player1, new Forest());
        noncreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        opponentCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of(new ArmorcraftJudge()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        int handBeforeTrigger = gd.playerHands.get(player1.getId()).size();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBeforeTrigger + 1);
    }

    @Test
    @DisplayName("A creature with several +1/+1 counters draws only one card")
    void drawsOneCardPerCreatureRatherThanPerCounter() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new ArmorcraftJudge());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of());

        harness.enterBattlefieldAndReturn(player1, new ArmorcraftJudge());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Draws nothing when your creatures have only other kinds of counters")
    void drawsNothingWhenNoCreatureHasPlusOneCounters() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new ArmorcraftJudge());
        creature.setCounterCount(CounterType.CHARGE, 2);
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of());

        harness.enterBattlefieldAndReturn(player1, new ArmorcraftJudge());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Counts creatures given +1/+1 counters in response, including itself")
    void countsCountersAddedBeforeResolutionIncludingOnTheJudgeItself() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new ArmorcraftJudge());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of());

        Permanent judge = harness.enterBattlefieldAndReturn(player1, new ArmorcraftJudge());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        judge.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Still draws for your other creatures when it leaves the battlefield before resolution")
    void drawsAfterLeavingTheBattlefield() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of());

        Permanent judge = harness.enterBattlefieldAndReturn(player1, new ArmorcraftJudge());
        judge.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.playerBattlefields.get(player1.getId()).remove(judge);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Does not count a creature whose +1/+1 counters were removed in response")
    void doesNotCountCountersRemovedBeforeResolution() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new ArmorcraftJudge());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of());

        harness.enterBattlefieldAndReturn(player1, new ArmorcraftJudge());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }
}
