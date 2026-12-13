package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TeyoDiamondbladeMage.class, GrizzlyBears.class, ChandraNalaar.class, Plains.class})
class TeyoDiamondbladeMageTest extends BaseCardTest {

    @Test
    @DisplayName("Creature target gains deathtouch and a +1/+1 counter")
    void creatureGetsDeathtouchAndCounter() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castAndResolve(bears.getId());

        assertThat(PermanentGrants.keywordsOf(gd, bears)).contains(Keyword.DEATHTOUCH);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(bears.getCounterCount(CounterType.LOYALTY)).isZero();
    }

    @Test
    @DisplayName("Planeswalker target gains deathtouch and a loyalty counter")
    void planeswalkerGetsDeathtouchAndLoyalty() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player1, new ChandraNalaar());
        chandra.setCounterCount(CounterType.LOYALTY, 6);

        castAndResolve(chandra.getId());

        assertThat(PermanentGrants.keywordsOf(gd, chandra)).contains(Keyword.DEATHTOUCH);
        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(7);
        assertThat(chandra.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Other permanent gains deathtouch but no counters")
    void landGetsOnlyDeathtouch() {
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());

        castAndResolve(plains.getId());

        assertThat(PermanentGrants.keywordsOf(gd, plains)).contains(Keyword.DEATHTOUCH);
        assertThat(plains.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(plains.getCounterCount(CounterType.LOYALTY)).isZero();
    }

    @Test
    @DisplayName("Deathtouch wears off at end of turn but the counter stays")
    void deathtouchWearsOff() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castAndResolve(bears.getId());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.keywordsOf(gd, bears)).doesNotContain(Keyword.DEATHTOUCH);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a permanent an opponent controls")
    void cannotTargetOpponentPermanent() {
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new TeyoDiamondbladeMage()));
        addMana();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, opponent.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("permanent you control");
    }

    private void castAndResolve(UUID targetId) {
        harness.setHand(player1, List.of(new TeyoDiamondbladeMage()));
        addMana();
        harness.castCreature(player1, 0, targetId);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }
}
