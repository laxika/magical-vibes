package com.github.laxika.magicalvibes.cards.a;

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

@CardUsed({ArniRenownedChampion.class, AirElemental.class, GrizzlyBears.class})
class ArniRenownedChampionTest extends BaseCardTest {

    @Test
    @DisplayName("Another creature you control entering gives Arni +X/+0, X that creature's power")
    void boostsByEnteringCreaturesPower() {
        Permanent arni = harness.addToBattlefieldAndReturn(player1, new ArniRenownedChampion());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, arni)).isEqualTo(5);
    }

    @Test
    @DisplayName("The boost wears off at end of turn")
    void boostWearsOff() {
        Permanent arni = harness.addToBattlefieldAndReturn(player1, new ArniRenownedChampion());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(3);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(1);
    }

    @Test
    @DisplayName("A creature an opponent controls entering does not trigger")
    void opponentsCreatureDoesNotTrigger() {
        Permanent arni = harness.addToBattlefieldAndReturn(player1, new ArniRenownedChampion());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(1);
    }
}
