package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FulminousForte.class, ChandraNalaar.class, FountainOfYouth.class, GrizzlyBears.class, HillGiant.class})
class FulminousForteTest extends BaseCardTest {

    private void prepareCast() {
        harness.setHand(player1, List.of(new FulminousForte()));
        harness.addMana(player1, ManaColor.RED, 3);
    }

    @Test
    @DisplayName("Mode 0 deals 1 damage to each creature and planeswalker opponents control only")
    void sweepHitsOnlyOpponentsCreaturesAndPlaneswalkers() {
        Permanent ownBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent ownChandra = harness.addToBattlefieldAndReturn(player1, new ChandraNalaar());
        ownChandra.setCounterCount(CounterType.LOYALTY, 5);
        Permanent opposingGiant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Permanent opposingChandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        opposingChandra.setCounterCount(CounterType.LOYALTY, 5);
        prepareCast();

        harness.castModalInstant(player1, 0, 0, null);
        harness.passBothPriorities();

        assertThat(opposingGiant.getMarkedDamage()).isEqualTo(1);
        assertThat(opposingChandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        assertThat(ownBear.getMarkedDamage()).isZero();
        assertThat(ownChandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
    }

    @Test
    @DisplayName("Mode 1 deals 5 damage to target creature")
    void dealsFiveToTargetCreature() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        prepareCast();

        harness.castModalInstant(player1, 0, 1, List.of(giant.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Hill Giant");
    }

    @Test
    @DisplayName("Mode 1 deals 5 damage to target planeswalker")
    void dealsFiveToTargetPlaneswalker() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        chandra.setCounterCount(CounterType.LOYALTY, 6);
        prepareCast();

        harness.castModalInstant(player1, 0, 1, List.of(chandra.getId()));
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
    }

    @Test
    @DisplayName("Mode 1 cannot target a noncreature nonplaneswalker permanent")
    void rejectsInvalidTarget() {
        Permanent fountain = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        prepareCast();

        assertThatThrownBy(() -> harness.castModalInstant(player1, 0, 1, List.of(fountain.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature or planeswalker");
    }
}
