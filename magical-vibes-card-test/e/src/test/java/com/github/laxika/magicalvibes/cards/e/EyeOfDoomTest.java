package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FogBank;
import com.github.laxika.magicalvibes.cards.d.DarksteelIngot;
import com.github.laxika.magicalvibes.cards.v.VorinclexMonstrousRaider;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EyeOfDoom.class, Forest.class, FogBank.class, DarksteelIngot.class, VorinclexMonstrousRaider.class})
class EyeOfDoomTest extends BaseCardTest {

    @Test
    @DisplayName("Each player in turn chooses any player's nonland permanent, then the doom counters are put together")
    void eachPlayerCanChooseAnyPlayersNonlandPermanentForDoomCounter() {
        Permanent player1Chosen = harness.addToBattlefieldAndReturn(player1, new FogBank());
        Permanent player1Other = harness.addToBattlefieldAndReturn(player1, new FogBank());
        harness.addToBattlefield(player1, new Forest());
        Permanent player2Chosen = harness.addToBattlefieldAndReturn(player2, new FogBank());
        Permanent player2Other = harness.addToBattlefieldAndReturn(player2, new FogBank());
        harness.addToBattlefield(player2, new Forest());

        castEye();

        Permanent eye = findPermanent(player1, "Eye of Doom");
        PendingInteraction.PermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(firstChoice.playerId()).isEqualTo(player1.getId());
        assertThat(firstChoice.validIds()).containsExactlyInAnyOrder(
                eye.getId(), player1Chosen.getId(), player1Other.getId(), player2Chosen.getId(), player2Other.getId());

        harness.handlePermanentChosen(player1, player2Chosen.getId());
        assertThat(player2Chosen.getCounterCount(CounterType.DOOM)).isZero();

        PendingInteraction.PermanentChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(secondChoice.playerId()).isEqualTo(player2.getId());
        assertThat(secondChoice.validIds()).containsExactlyInAnyOrder(
                eye.getId(), player1Chosen.getId(), player1Other.getId(), player2Chosen.getId(), player2Other.getId());

        harness.handlePermanentChosen(player2, player1Chosen.getId());

        assertThat(player1Chosen.getCounterCount(CounterType.DOOM)).isEqualTo(1);
        assertThat(player2Chosen.getCounterCount(CounterType.DOOM)).isEqualTo(1);
        assertThat(player1Other.getCounterCount(CounterType.DOOM)).isZero();
        assertThat(player2Other.getCounterCount(CounterType.DOOM)).isZero();
    }

    @Test
    @DisplayName("Sacrificing it destroys every permanent with a doom counter")
    void sacrificeAbilityDestroysEveryPermanentWithDoomCounter() {
        Permanent eye = harness.addToBattlefieldAndReturn(player1, new EyeOfDoom());
        eye.setSummoningSick(false);
        Permanent markedOwn = harness.addToBattlefieldAndReturn(player1, new FogBank());
        Permanent markedOpponent = harness.addToBattlefieldAndReturn(player2, new FogBank());
        Permanent unmarked = harness.addToBattlefieldAndReturn(player2, new FogBank());
        markedOwn.setCounterCount(CounterType.DOOM, 1);
        markedOpponent.setCounterCount(CounterType.DOOM, 1);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Eye of Doom");
        harness.assertInGraveyard(player1, "Fog Bank");
        harness.assertInGraveyard(player2, "Fog Bank");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(unmarked);
    }

    @Test
    @DisplayName("A permanent both players choose gets a doom counter from each (ruling)")
    void bothPlayersCanChooseTheSamePermanent() {
        Permanent chosen = harness.addToBattlefieldAndReturn(player1, new FogBank());
        Permanent other = harness.addToBattlefieldAndReturn(player2, new FogBank());
        castEye();

        harness.handlePermanentChosen(player1, chosen.getId());
        assertThat(chosen.getCounterCount(CounterType.DOOM)).isZero();
        harness.handlePermanentChosen(player2, chosen.getId());

        assertThat(chosen.getCounterCount(CounterType.DOOM)).isEqualTo(2);
        assertThat(other.getCounterCount(CounterType.DOOM)).isZero();
        assertThat(findPermanent(player1, "Eye of Doom").getCounterCount(CounterType.DOOM)).isZero();
    }

    @Test
    @DisplayName("Each player puts the counter on what they chose, so a replacement reading who puts it sees that player")
    void eachChooserPutsTheCounterOnWhatTheyChose() {
        harness.addToBattlefield(player2, new VorinclexMonstrousRaider());
        Permanent player1Choice = harness.addToBattlefieldAndReturn(player1, new FogBank());
        Permanent player2Choice = harness.addToBattlefieldAndReturn(player2, new FogBank());
        castEye();

        harness.handlePermanentChosen(player1, player1Choice.getId());
        harness.handlePermanentChosen(player2, player2Choice.getId());

        assertThat(player1Choice.getCounterCount(CounterType.DOOM)).isZero();
        assertThat(player2Choice.getCounterCount(CounterType.DOOM)).isEqualTo(2);
    }

    @Test
    @DisplayName("A permanent both players choose gets each player's counter as that player puts it")
    void permanentBothChooseGetsEachCounterAsItsChooserPutsIt() {
        harness.addToBattlefield(player2, new VorinclexMonstrousRaider());
        Permanent chosen = harness.addToBattlefieldAndReturn(player1, new FogBank());
        castEye();

        harness.handlePermanentChosen(player1, chosen.getId());
        harness.handlePermanentChosen(player2, chosen.getId());

        assertThat(chosen.getCounterCount(CounterType.DOOM)).isEqualTo(2);
    }

    @Test
    @DisplayName("With the Eye the only nonland permanent, each player chooses it unasked and it gets two counters")
    void loneEyeReceivesBothCountersWithoutAnInteractiveChoice() {
        castEye();

        assertThat(findPermanent(player1, "Eye of Doom").getCounterCount(CounterType.DOOM)).isEqualTo(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A land with a doom counter is destroyed after the sacrifice cost is paid")
    void sacrificeIsPaidBeforeDestructionAndMarkedLandsAreDestroyed() {
        harness.addToBattlefield(player1, new EyeOfDoom());
        Permanent markedLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        markedLand.setCounterCount(CounterType.DOOM, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);

        harness.assertInGraveyard(player1, "Eye of Doom");
        harness.assertOnBattlefield(player2, "Forest");
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("An indestructible permanent survives and keeps its doom counter (ruling)")
    void indestructiblePermanentSurvivesWithItsDoomCounter() {
        harness.addToBattlefield(player1, new EyeOfDoom());
        Permanent ingot = harness.addToBattlefieldAndReturn(player2, new DarksteelIngot());
        ingot.setCounterCount(CounterType.DOOM, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Eye of Doom");
        harness.assertOnBattlefield(player2, "Darksteel Ingot");
        assertThat(ingot.getCounterCount(CounterType.DOOM)).isEqualTo(1);
    }

    private void castEye() {
        harness.castFromHand(player1, new EyeOfDoom(), "{4}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
