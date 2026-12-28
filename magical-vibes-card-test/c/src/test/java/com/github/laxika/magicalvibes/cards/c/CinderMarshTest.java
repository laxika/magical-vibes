package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.a.Annex;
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

@CardUsed({CinderMarsh.class, Annex.class})
class CinderMarshTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping for colorless adds {C} and the land untaps normally")
    void tapForColorlessDoesNotSkipUntap() {
        Permanent marsh = addReadyMarsh(player1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(marsh.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, marsh.getId())).isZero();
        // Mana ability — does not use the stack
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Tapping for black adds {B} and the land skips its next untap")
    void tapForBlackSkipsUntap() {
        Permanent marsh = addReadyMarsh(player1);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(marsh.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, marsh.getId())).isGreaterThan(0);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Tapping for red adds {R} and the land skips its next untap")
    void tapForRedSkipsUntap() {
        Permanent marsh = addReadyMarsh(player1);

        harness.activateAbility(player1, 0, 2, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(marsh.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, marsh.getId())).isGreaterThan(0);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The land stays tapped through the next untap step, then untaps the turn after")
    void staysTappedForOneUntapStep() {
        Permanent marsh = addReadyMarsh(player1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 1, null, null);

        advanceToNextTurn(player1);
        advanceToNextTurn(player2);
        assertThat(marsh.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, marsh.getId())).isZero();

        advanceToNextTurn(player1);
        advanceToNextTurn(player2);
        assertThat(marsh.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Colorless mana allows the land to untap at its controller's next untap step")
    void colorlessManaUntapsNormally() {
        Permanent marsh = addReadyMarsh(player1);
        harness.activateAbility(player1, 0, 0, null, null);

        harness.performUntapStep(player1);

        assertThat(marsh.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Red mana skips only the activating player's next untap step")
    void redManaSkipsOnlyOneUntap() {
        Permanent marsh = addReadyMarsh(player1);
        harness.activateAbility(player1, 0, 2, null, null);

        harness.performUntapStep(player2);
        assertThat(marsh.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(marsh.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(marsh.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A new controller can untap the land before the activating player's next untap step")
    void changingControllerDoesNotRestrictNewControllersUntap() {
        Permanent marsh = addReadyMarsh(player2);
        harness.activateAbility(player2, 0, 1, null, null);
        harness.setHand(player1, List.of(new Annex()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castEnchantment(player1, 0, marsh.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(marsh);

        harness.performUntapStep(player1);

        assertThat(marsh.isTapped()).isFalse();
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

    private Permanent addReadyMarsh(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new CinderMarsh());
        perm.setSummoningSick(false);
        return perm;
    }
}
