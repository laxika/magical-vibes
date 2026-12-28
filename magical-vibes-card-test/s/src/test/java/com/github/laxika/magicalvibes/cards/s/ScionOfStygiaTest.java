package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.d.DireWolfProwler;
import com.github.laxika.magicalvibes.cards.p.PowerWordKill;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.effect.normalfx.D20RollService;
import com.github.laxika.magicalvibes.service.effect.normalfx.RollD20EffectHandler;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ScionOfStygia.class, DireWolfProwler.class, PowerWordKill.class})
class ScionOfStygiaTest extends BaseCardTest {

    private RollD20EffectHandler rollD20EffectHandler;
    private D20RollService originalD20RollService;

    @BeforeEach
    void captureD20RollService() {
        rollD20EffectHandler = GameTestEngineContext.get().getBean(RollD20EffectHandler.class);
        originalD20RollService = (D20RollService) ReflectionTestUtils.getField(
                rollD20EffectHandler, "d20RollService");
    }

    @AfterEach
    void restoreD20RollService() {
        ReflectionTestUtils.setField(rollD20EffectHandler, "d20RollService", originalD20RollService);
    }

    @Test
    @DisplayName("A result from 1 through 9 taps the target creature")
    void lowResultTapsTarget() {
        setRoll(9);
        Permanent target = addTarget();

        castScion(target);

        assertThat(target.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, target.getId())).isZero();
    }

    @Test
    @DisplayName("A result from 10 through 20 taps the target and skips its next untap")
    void highResultTapsAndLocksTarget() {
        setRoll(10);
        Permanent target = addTarget();

        castScion(target);

        assertThat(target.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, target.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a creature controlled by Scion of Stygia's controller")
    void cannotTargetOwnCreature() {
        setRoll(20);
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new DireWolfProwler());
        harness.setHand(player1, java.util.List.of(new ScionOfStygia()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, 0, ownCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A low result allows the target to untap normally")
    void lowResultDoesNotPreventUntapping() {
        setRoll(1);
        Permanent target = addTarget();

        castScion(target);
        harness.performUntapStep(player2);

        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A natural twenty prevents only the target controller's next untap")
    void naturalTwentyLocksOnlyOneControllerUntapStep() {
        setRoll(20);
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
        setRoll(10);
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
        setRoll(9);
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
        setRoll(20);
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

    private void setRoll(int result) {
        ReflectionTestUtils.setField(rollD20EffectHandler, "d20RollService", new FixedD20RollService(result));
    }

    private static final class FixedD20RollService extends D20RollService {

        private final int result;

        private FixedD20RollService(int result) {
            this.result = result;
        }

        @Override
        public int roll(GameData gameData) {
            return result;
        }
    }
}
