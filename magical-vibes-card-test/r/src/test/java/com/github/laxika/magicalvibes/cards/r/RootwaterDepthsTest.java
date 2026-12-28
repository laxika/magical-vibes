package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.v.VedalkenPlotter;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RootwaterDepths.class, VedalkenPlotter.class})
class RootwaterDepthsTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping for colorless adds {C} and the land untaps normally")
    void tapForColorlessDoesNotSkipUntap() {
        Permanent depths = addCreatureReady(player1, new RootwaterDepths());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(depths.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, depths.getId())).isZero();
        // Mana ability — does not use the stack
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Tapping for blue adds {U} and the land skips its next untap")
    void tapForBlueSkipsUntap() {
        Permanent depths = addCreatureReady(player1, new RootwaterDepths());

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(depths.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, depths.getId())).isGreaterThan(0);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Tapping for black adds {B} and the land skips its next untap")
    void tapForBlackSkipsUntap() {
        Permanent depths = addCreatureReady(player1, new RootwaterDepths());

        harness.activateAbility(player1, 0, 2, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(depths.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, depths.getId())).isGreaterThan(0);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The land stays tapped through the next untap step, then untaps the turn after")
    void staysTappedForOneUntapStep() {
        Permanent depths = addCreatureReady(player1, new RootwaterDepths());
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 1, null, null);

        advanceToNextTurn(player1);
        advanceToNextTurn(player2);
        assertThat(depths.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, depths.getId())).isZero();

        advanceToNextTurn(player1);
        advanceToNextTurn(player2);
        assertThat(depths.isTapped()).isFalse();
    }

    private void advanceToNextTurn(Player currentActivePlayer) {
        harness.forceActivePlayer(currentActivePlayer);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        Player nextActivePlayer = currentActivePlayer == player1 ? player2 : player1;
        harness.passUntil(nextActivePlayer, TurnStep.UPKEEP);
    }

    @Test
    @DisplayName("Colorless mana leaves the land free to untap normally")
    void colorlessManaAllowsNextUntap() {
        Permanent depths = addCreatureReady(player1, new RootwaterDepths());
        harness.activateAbility(player1, 0, 0, null, null);

        harness.performUntapStep(player1);
        assertThat(depths.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Black mana prevents untapping for exactly one untap step")
    void blackManaPreventsExactlyOneUntap() {
        Permanent depths = addCreatureReady(player1, new RootwaterDepths());
        harness.activateAbility(player1, 0, 2, null, null);

        harness.performUntapStep(player1);
        assertThat(depths.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(depths.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A colored mana activation does not prevent untapping during a new controller's untap step")
    void controlChangeDoesNotTransferUntapRestriction() {
        Permanent depths = addCreatureReady(player1, new RootwaterDepths());
        Permanent otherLand = harness.addToBattlefieldAndReturn(player2, new RootwaterDepths());
        harness.activateAbility(player1, 0, 1, null, null);

        harness.setHand(player1, List.of(new VedalkenPlotter()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0, List.of(depths.getId(), otherLand.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(depths);
        assertThat(depths.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(depths.isTapped()).isFalse();
    }
}
