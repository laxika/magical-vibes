package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AkoumHellhound.class, Forest.class})
class AkoumHellhoundTest extends BaseCardTest {

    @Test
    @DisplayName("Landfall gives Akoum Hellhound +2/+2 until end of turn")
    void landfallBoostsAkoumHellhound() {
        Permanent hellhound = harness.addToBattlefieldAndReturn(player1, new AkoumHellhound());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, hellhound)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, hellhound)).isEqualTo(3);
    }

    @Test
    @DisplayName("Lands put onto the battlefield trigger landfall and repeated boosts stack")
    void landsEnteringWithoutBeingPlayedStackBoosts() {
        Permanent hellhound = harness.addToBattlefieldAndReturn(player1, new AkoumHellhound());

        harness.enterBattlefieldAndReturn(player1, new Forest());

        assertThat(gqs.getEffectivePower(gd, hellhound)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, hellhound)).isEqualTo(1);

        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, hellhound)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, hellhound)).isEqualTo(3);

        harness.enterBattlefieldAndReturn(player1, new Forest());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, hellhound)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, hellhound)).isEqualTo(5);

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, hellhound)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, hellhound)).isEqualTo(1);
    }

    @Test
    @DisplayName("Each Akoum Hellhound boosts itself independently")
    void eachHellhoundBoostsItself() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AkoumHellhound());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AkoumHellhound());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(3);
    }

    @Test
    @DisplayName("An opponent's land does not trigger Akoum Hellhound")
    void opponentLandDoesNotTrigger() {
        Permanent hellhound = harness.addToBattlefieldAndReturn(player1, new AkoumHellhound());
        harness.setHand(player2, List.of(new Forest()));

        harness.forceActivePlayer(player2);
        harness.playLand(player2, 0);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, hellhound)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, hellhound)).isEqualTo(1);
    }

    @Test
    @DisplayName("A nonland permanent entering under your control does not trigger Akoum Hellhound")
    void nonlandPermanentDoesNotTrigger() {
        Permanent hellhound = harness.addToBattlefieldAndReturn(player1, new AkoumHellhound());

        harness.enterBattlefieldAndReturn(player1, new AkoumHellhound());

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, hellhound)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, hellhound)).isEqualTo(1);
    }

    @Test
    @DisplayName("Landfall boost wears off at end of turn")
    void landfallBoostWearsOff() {
        Permanent hellhound = harness.addToBattlefieldAndReturn(player1, new AkoumHellhound());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, hellhound)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, hellhound)).isEqualTo(1);
    }
}
