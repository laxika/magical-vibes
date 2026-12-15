package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import com.github.laxika.magicalvibes.model.CounterType;

@CardUsed({StormFleetAerialist.class})
class StormFleetAerialistTest extends BaseCardTest {

    @Test
    @DisplayName("Cast without raid — enters as 1/2 with no counters")
    void castWithoutRaid() {
        harness.setHand(player1, List.of(new StormFleetAerialist()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent aerialist = findPermanent(player1, "Storm Fleet Aerialist");
        assertThat(aerialist).isNotNull();
        assertThat(aerialist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(0);
    }

    @Test
    @DisplayName("Cast without raid — creature enters battlefield")
    void creatureEntersWithoutRaid() {
        harness.setHand(player1, List.of(new StormFleetAerialist()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Storm Fleet Aerialist");
    }

    @Test
    @DisplayName("Cast with raid — enters as 2/3 with one +1/+1 counter")
    void castWithRaid() {
        markAttackedThisTurn();
        harness.setHand(player1, List.of(new StormFleetAerialist()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent aerialist = findPermanent(player1, "Storm Fleet Aerialist");
        assertThat(aerialist).isNotNull();
        assertThat(aerialist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cast with raid — log message includes counter info")
    void castWithRaidLogMessage() {
        markAttackedThisTurn();
        harness.setHand(player1, List.of(new StormFleetAerialist()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log ->
                log.contains("Storm Fleet Aerialist") && log.contains("+1/+1 counter"));
    }

    @Test
    @DisplayName("Raid counter is a replacement effect — no ETB trigger on stack")
    void raidCounterIsReplacementEffect() {
        markAttackedThisTurn();
        harness.setHand(player1, List.of(new StormFleetAerialist()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Opponent attacking does not count for your raid")
    void opponentAttackDoesNotCountForRaid() {
        CombatHistoryFixtures.attacked(gd, player2.getId());
        harness.setHand(player1, List.of(new StormFleetAerialist()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent aerialist = findPermanent(player1, "Storm Fleet Aerialist");
        assertThat(aerialist).isNotNull();
        assertThat(aerialist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(0);
    }

    @Test
    @DisplayName("Raid also applies when entering without being cast")
    void entersWithoutCastingWithRaid() {
        markAttackedThisTurn();

        Permanent aerialist = harness.enterBattlefieldAndReturn(player1, new StormFleetAerialist());

        assertThat(aerialist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Entering without being cast does not grant a counter without raid")
    void entersWithoutCastingWithoutRaid() {
        Permanent aerialist = harness.enterBattlefieldAndReturn(player1, new StormFleetAerialist());

        assertThat(aerialist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Declaring no attackers does not enable raid")
    void declaringNoAttackersDoesNotEnableRaid() {
        addCreatureReady(player1, new StormFleetAerialist());
        declareAttackers(List.of());

        Permanent aerialist = harness.enterBattlefieldAndReturn(player1, new StormFleetAerialist());

        assertThat(aerialist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Raid remains enabled after the attacking creature leaves the battlefield")
    void raidRemainsEnabledAfterAttackerLeaves() {
        addCreatureReady(player1, new StormFleetAerialist());
        declareAttackers(List.of(0));
        gd.playerBattlefields.get(player1.getId()).clear();

        Permanent aerialist = harness.enterBattlefieldAndReturn(player1, new StormFleetAerialist());

        assertThat(aerialist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private void markAttackedThisTurn() {
        CombatHistoryFixtures.attacked(gd, player1.getId());
    }

}
