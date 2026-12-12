package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Gardenize.class, GrizzlyBears.class, Shock.class})
class GardenizeTest extends BaseCardTest {

    @Test
    @DisplayName("A creature you control dying puts a charge counter on Gardenize")
    void ownCreatureDyingAddsChargeCounter() {
        Permanent gardenize = harness.addToBattlefieldAndReturn(player1, new Gardenize());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        killWithShock(player1, bears);
        harness.passBothPriorities();

        assertThat(gardenize.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's creature dying does not add a charge counter")
    void opponentCreatureDyingDoesNothing() {
        Permanent gardenize = harness.addToBattlefieldAndReturn(player1, new Gardenize());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        killWithShock(player1, bears);
        harness.passBothPriorities();

        assertThat(gardenize.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @DisplayName("Your first main phase adds {G} for each charge counter")
    void firstMainPhaseAddsGreenPerCounter() {
        Permanent gardenize = harness.addToBattlefieldAndReturn(player1, new Gardenize());
        gardenize.setCounterCount(CounterType.CHARGE, 3);

        advanceToFirstMainPhase(player1);
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3);
    }

    @Test
    @DisplayName("An opponent's first main phase adds no mana")
    void opponentsFirstMainPhaseAddsNoMana() {
        Permanent gardenize = harness.addToBattlefieldAndReturn(player1, new Gardenize());
        gardenize.setCounterCount(CounterType.CHARGE, 3);

        advanceToFirstMainPhase(player2);
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isZero();
    }

    private void killWithShock(Player caster, Permanent creature) {
        harness.setHand(caster, List.of(new Shock()));
        harness.addMana(caster, ManaColor.RED, 1);
        harness.castAndResolveInstant(caster, 0, creature.getId());
    }

    private void advanceToFirstMainPhase(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.PRECOMBAT_MAIN);
    }
}
