package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.a.AngelOfMercy;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({LyraArchangelOfDawn.class, AngelOfMercy.class, GrizzlyBears.class})
class LyraArchangelOfDawnTest extends BaseCardTest {

    @Test
    @DisplayName("Gaining life puts a +1/+1 counter on each Angel you control, including Lyra")
    void putsCountersOnControlledAngels() {
        Permanent lyra = harness.addToBattlefieldAndReturn(player1, new LyraArchangelOfDawn());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentAngel = harness.addToBattlefieldAndReturn(player2, new AngelOfMercy());
        harness.setLife(player1, 20);

        Permanent angel = harness.enterBattlefieldAndReturn(player1, new AngelOfMercy());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 23);
        assertThat(lyra.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(angel.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(opponentAngel.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("An opponent gaining life does not trigger")
    void opponentLifeGainDoesNotTrigger() {
        Permanent lyra = harness.addToBattlefieldAndReturn(player1, new LyraArchangelOfDawn());
        harness.setLife(player2, 20);

        harness.enterBattlefieldAndReturn(player2, new AngelOfMercy());
        harness.passBothPriorities();

        harness.assertLife(player2, 23);
        assertThat(gd.stack).isEmpty();
        assertThat(lyra.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }
}
