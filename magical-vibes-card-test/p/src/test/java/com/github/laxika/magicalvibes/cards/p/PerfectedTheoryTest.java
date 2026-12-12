package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PerfectedTheory.class, GrizzlyBears.class})
class PerfectedTheoryTest extends BaseCardTest {

    private Permanent castOnOpponentBears(int mode) {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new PerfectedTheory()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, mode, bears.getId());
        harness.passBothPriorities();
        return bears;
    }

    @Test
    @DisplayName("First mode makes target creature's base power and toughness 1/1")
    void firstModeSetsOneOne() {
        Permanent bears = castOnOpponentBears(0);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(1);
    }

    @Test
    @DisplayName("Second mode makes target creature's base power and toughness 4/5")
    void secondModeSetsFourFive() {
        Permanent bears = castOnOpponentBears(1);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(5);
    }

    @Test
    @DisplayName("Base power and toughness revert at end of turn")
    void wearsOffAtEndOfTurn() {
        Permanent bears = castOnOpponentBears(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }
}
