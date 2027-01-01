package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WarpingWurm.class})
class WarpingWurmTest extends BaseCardTest {

    @Test
    @DisplayName("Printed phasing phases the Wurm out during its controller's untap step")
    void phasesOutOnUntap() {
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new WarpingWurm());

        emptyBothHands();
        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep(); // player1's untap step

        assertThat(gd.phasedOutPermanents.get(player1.getId())).contains(wurm);
    }

    @Test
    @DisplayName("Phasing back in puts a +1/+1 counter on the Wurm")
    void phasesInWithCounter() {
        giveManaSource(player1);
        giveManaSource(player2);
        emptyBothHands();
        Permanent wurm = phasedOutWurm();

        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep(); // player1's untap step phases it back in
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(wurm);

        payUpkeepCostAndResolveTriggers();

        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Phasing in again puts another +1/+1 counter on the Wurm")
    void phasesInAgainWithAnotherCounter() {
        giveManaSource(player1);
        giveManaSource(player2);
        emptyBothHands();
        Permanent wurm = phasedOutWurm();

        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep();
        payUpkeepCostAndResolveTriggers();
        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep(); // printed phasing phases it out again
        harness.passBothPriorities();
        assertThat(gd.phasedOutPermanents.get(player1.getId())).contains(wurm);

        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep();
        payUpkeepCostAndResolveTriggers();

        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Declining to pay {2}{G}{U} at upkeep phases the Wurm out")
    void declinePhasesOut() {
        giveManaSource(player1);
        giveManaSource(player2);
        emptyBothHands();
        Permanent wurm = phasedOutWurm();

        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep();
        resolveUntilPayPrompt();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(wurm);
        assertThat(gd.phasedOutPermanents.get(player1.getId())).contains(wurm);
    }

    @Test
    @DisplayName("Paying {2}{G}{U} keeps the Wurm on the battlefield and spends the mana")
    void payKeepsItOnBattlefield() {
        giveManaSource(player1);
        giveManaSource(player2);
        emptyBothHands();
        Permanent wurm = phasedOutWurm();

        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep();
        resolveUntilPayPrompt();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(wurm);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("The Wurm neither phases nor triggers its upkeep ability on its opponent's turn")
    void opponentUpkeepDoesNotAffectWurm() {
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new WarpingWurm());

        advanceToNextTurnUpkeep();

        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(wurm);
        assertThat(gd.stack).isEmpty();
        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A Wurm phased out during untap has no upkeep payment trigger")
    void phasedOutWurmDoesNotTriggerAtUpkeep() {
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new WarpingWurm());

        emptyBothHands();
        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep();

        assertThat(gd.activePlayerId).isEqualTo(player1.getId());
        assertThat(gd.currentStep).isEqualTo(TurnStep.UPKEEP);
        assertThat(gd.phasedOutPermanents.get(player1.getId())).contains(wurm);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A tapped Wurm phases in before untapping and receives its counter only on trigger resolution")
    void phasesInBeforeUntappingAndCounterResolution() {
        giveManaSource(player1);
        giveManaSource(player2);
        emptyBothHands();
        Permanent wurm = phasedOutWurm();
        wurm.tap();

        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(wurm);
        assertThat(wurm.isTapped()).isFalse();
        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        payUpkeepCostAndResolveTriggers();

        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
    /**
     * Returns a Wurm that has already phased out through the untap-step turn-based action, so the
     * next time its controller untaps it phases back in.
     */
    private Permanent phasedOutWurm() {
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new WarpingWurm());
        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep(); // player1's untap step — printed phasing phases it out
        harness.passBothPriorities();
        assertThat(gd.phasedOutPermanents.get(player1.getId())).contains(wurm);
        return wurm;
    }

    /**
     * Both the phase-in trigger and the upkeep payment trigger are on the stack; their order is the
     * controller's choice, so pay for the upkeep trigger whenever it is reached and let the rest resolve.
     */
    private void payUpkeepCostAndResolveTriggers() {
        resolveUntilPayPrompt();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
    }

    private void resolveUntilPayPrompt() {
        for (int i = 0; i < 3 && !(gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice); i++) {
            harness.passBothPriorities();
        }
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }
}
