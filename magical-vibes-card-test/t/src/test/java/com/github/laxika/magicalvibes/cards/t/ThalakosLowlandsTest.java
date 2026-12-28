package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ThalakosLowlands.class})
class ThalakosLowlandsTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping for colorless adds {C} and the land untaps normally")
    void tapForColorlessDoesNotSkipUntap() {
        Permanent lowlands = addReadyLowlands(player1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(lowlands.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, lowlands.getId())).isZero();
        // Mana ability — does not use the stack
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Tapping for white adds {W} and the land skips its next untap")
    void tapForWhiteSkipsUntap() {
        Permanent lowlands = addReadyLowlands(player1);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(lowlands.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, lowlands.getId())).isGreaterThan(0);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Tapping for blue adds {U} and the land skips its next untap")
    void tapForBlueSkipsUntap() {
        Permanent lowlands = addReadyLowlands(player1);

        harness.activateAbility(player1, 0, 2, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(lowlands.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, lowlands.getId())).isGreaterThan(0);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A colored activation only keeps the activated land tapped")
    void coloredActivationOnlySkipsSourceLand() {
        Permanent activatedLowlands = addReadyLowlands(player1);
        Permanent otherLowlands = addReadyLowlands(player1);
        otherLowlands.tap();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.performUntapStep(player1);

        assertThat(activatedLowlands.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, activatedLowlands.getId())).isZero();
        assertThat(otherLowlands.isTapped()).isFalse();

        harness.performUntapStep(player1);

        assertThat(activatedLowlands.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The land stays tapped through the next untap step, then untaps the turn after")
    void staysTappedForOneUntapStep() {
        Permanent lowlands = addReadyLowlands(player1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, 1, null, null);

        advanceToNextTurn(player1);
        advanceToNextTurn(player2);
        assertThat(lowlands.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, lowlands.getId())).isZero();

        advanceToNextTurn(player1);
        advanceToNextTurn(player2);
        assertThat(lowlands.isTapped()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    @DisplayName("Colored mana does not prevent untapping for a new controller")
    void newControllerUntapsNormally(int abilityIndex) {
        Permanent lowlands = addReadyLowlands(player1);
        harness.activateAbility(player1, 0, abilityIndex, null, null);

        gd.playerBattlefields.get(player1.getId()).remove(lowlands);
        gd.playerBattlefields.get(player2.getId()).add(lowlands);
        harness.performUntapStep(player2);

        assertThat(lowlands.isTapped()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    @DisplayName("Colored mana restriction expires on the activating player's next untap even after control changes")
    void restrictionExpiresDuringActivatingPlayersUntap(int abilityIndex) {
        Permanent lowlands = addReadyLowlands(player1);
        harness.activateAbility(player1, 0, abilityIndex, null, null);

        gd.playerBattlefields.get(player1.getId()).remove(lowlands);
        gd.playerBattlefields.get(player2.getId()).add(lowlands);
        harness.performUntapStep(player1);
        gd.playerBattlefields.get(player2.getId()).remove(lowlands);
        gd.playerBattlefields.get(player1.getId()).add(lowlands);
        harness.performUntapStep(player1);

        assertThat(lowlands.isTapped()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    @DisplayName("An opponent's untap does not consume the colored mana restriction")
    void opponentsUntapDoesNotConsumeRestriction(int abilityIndex) {
        Permanent lowlands = addReadyLowlands(player1);
        harness.activateAbility(player1, 0, abilityIndex, null, null);

        harness.performUntapStep(player2);
        assertThat(lowlands.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(lowlands.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(lowlands.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Colorless mana allows the land to untap at the next untap step")
    void colorlessManaUntapsAtNextStep() {
        Permanent lowlands = addReadyLowlands(player1);
        harness.activateAbility(player1, 0, 0, null, null);

        harness.performUntapStep(player1);

        assertThat(lowlands.isTapped()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    @DisplayName("Colored mana restriction expires even if the land is already untapped")
    void restrictionExpiresWhileAlreadyUntapped(int abilityIndex) {
        Permanent lowlands = addReadyLowlands(player1);
        harness.activateAbility(player1, 0, abilityIndex, null, null);
        lowlands.untap();

        harness.performUntapStep(player1);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.performUntapStep(player1);

        assertThat(lowlands.isTapped()).isFalse();
    }

    private void advanceToNextTurn(Player currentActivePlayer) {
        harness.forceActivePlayer(currentActivePlayer);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        Player nextActivePlayer = currentActivePlayer == player1 ? player2 : player1;
        harness.passUntil(nextActivePlayer, TurnStep.UPKEEP);
    }

    private Permanent addReadyLowlands(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new ThalakosLowlands());
        perm.setSummoningSick(false);
        return perm;
    }
}
