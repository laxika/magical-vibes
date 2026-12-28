package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.d.DireWolfProwler;
import com.github.laxika.magicalvibes.cards.p.PowerWordKill;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ScionOfStygia.class, DireWolfProwler.class, PowerWordKill.class})
class ScionOfStygiaTest extends BaseCardTest {

    @Test
    @DisplayName("A result from 1 through 9 taps the target creature")
    void lowResultTapsTarget() {
        harness.forceDieRolls(9);
        Permanent target = addTarget();

        castScion(target);

        assertThat(target.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, target.getId())).isZero();
    }

    @Test
    @DisplayName("A result from 10 through 20 taps the target and skips its next untap")
    void highResultTapsAndLocksTarget() {
        harness.forceDieRolls(10);
        Permanent target = addTarget();

        castScion(target);

        assertThat(target.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, target.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a creature controlled by Scion of Stygia's controller")
    void cannotTargetOwnCreature() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new DireWolfProwler());
        harness.setHand(player1, java.util.List.of(new ScionOfStygia()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, 0, ownCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(harness.diceRolled()).isEmpty();
    }

    @Test
    @DisplayName("A low result allows the target to untap normally")
    void lowResultDoesNotPreventUntapping() {
        harness.forceDieRolls(1);
        Permanent target = addTarget();

        castScion(target);
        harness.performUntapStep(player2);

        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A natural twenty prevents only the target controller's next untap")
    void naturalTwentyLocksOnlyOneControllerUntapStep() {
        harness.forceDieRolls(20);
        Permanent target = addTarget();

        castScion(target);
        harness.performUntapStep(player1);
        assertThat(target.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, target.getId())).isEqualTo(1);

        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, target.getId())).isZero();

        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The high result locks a creature that was already tapped")
    void alreadyTappedTargetStillSkipsUntap() {
        harness.forceDieRolls(10);
        Permanent target = addTarget();
        target.tap();

        castScion(target);
        harness.performUntapStep(player2);

        assertThat(target.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Flash allows Scion of Stygia to resolve during the opponent's turn")
    void canCastDuringOpponentsTurn() {
        harness.forceDieRolls(9);
        Permanent target = addTarget();
        harness.forceActivePlayer(player2);
        harness.ensurePriority(player1);

        castScion(target);

        harness.assertOnBattlefield(player1, "Scion of Stygia");
        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Removing the sole target before the trigger resolves prevents the die roll")
    void doesNotRollWhenTargetLeavesBattlefield() {
        Permanent target = addTarget();
        harness.setHand(player1, java.util.List.of(new ScionOfStygia()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Scion of Stygia");
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, java.util.List.of(new PowerWordKill()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.assertInGraveyard(player2, "Dire Wolf Prowler");
        resolveAllTriggers();

        assertThat(gameLogContains("rolls a d20 for Scion of Stygia")).isFalse();
        harness.assertOnBattlefield(player1, "Scion of Stygia");
        assertThat(gd.stack).isEmpty();
        assertThat(harness.diceRolled()).isEmpty();
    }

    private Permanent addTarget() {
        return harness.addToBattlefieldAndReturn(player2, new DireWolfProwler());
    }

    private void castScion(Permanent target) {
        harness.setHand(player1, java.util.List.of(new ScionOfStygia()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0, 0, target.getId());
        resolveAllTriggers();
    }
}
