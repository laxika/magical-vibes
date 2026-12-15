package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DesperateFuturescribe.class, GrizzlyBears.class})
class DesperateFuturescribeTest extends BaseCardTest {

    private void advanceToCombat() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);
    }

    @Test
    @DisplayName("Gives another creature you control +1/+1 until end of turn without scry or surveil")
    void boostsWithoutScryOrSurveil() {
        harness.addToBattlefield(player1, new DesperateFuturescribe());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        advanceToCombat();
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, bears)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bears)).isEqualTo(1);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Puts a +1/+1 counter instead if you've scried this turn")
    void counterAfterScry() {
        harness.addToBattlefield(player1, new DesperateFuturescribe());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        advanceToCombat();
        LibraryHistoryFixtures.scried(gd, player1.getId());
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, bears)).isZero();
    }

    @Test
    @DisplayName("Puts a +1/+1 counter instead if you've surveilled this turn")
    void counterAfterSurveil() {
        harness.addToBattlefield(player1, new DesperateFuturescribe());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        advanceToCombat();
        LibraryHistoryFixtures.surveilled(gd, player1.getId());
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, bears)).isZero();
    }

    @Test
    @DisplayName("An opponent's scry doesn't upgrade the ability")
    void opponentScryDoesNotCount() {
        harness.addToBattlefield(player1, new DesperateFuturescribe());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        advanceToCombat();
        LibraryHistoryFixtures.scried(gd, player2.getId());
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, bears)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target itself")
    void cannotTargetItself() {
        Permanent scribe = harness.addToBattlefieldAndReturn(player1, new DesperateFuturescribe());
        harness.addToBattlefield(player1, new GrizzlyBears());

        advanceToCombat();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, scribe.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a creature an opponent controls")
    void cannotTargetOpponentCreature() {
        harness.addToBattlefield(player1, new DesperateFuturescribe());
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent enemy = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToCombat();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, enemy.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
