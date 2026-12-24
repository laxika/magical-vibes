package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.CrewHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlacrianJaguar.class})
class AlacrianJaguarTest extends BaseCardTest {

    @Test
    @DisplayName("Saddle 1 taps another creature and saddles Alacrian Jaguar")
    void saddleTapsAnotherCreature() {
        Permanent jaguar = addCreatureReady(player1, new AlacrianJaguar());
        Permanent helper = addCreatureReady(player1, new AlacrianJaguar());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(CrewHistory.isSaddled(gd.turnHistory(), jaguar.getId())).isTrue();
        assertThat(helper.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Attacking while saddled gives Alacrian Jaguar +2/+2 until end of turn")
    void attacksWhileSaddled() {
        Permanent jaguar = addCreatureReady(player1, new AlacrianJaguar());
        addCreatureReady(player1, new AlacrianJaguar());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, jaguar)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, jaguar)).isEqualTo(6);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(CrewHistory.isSaddled(gd.turnHistory(), jaguar.getId())).isFalse();
        assertThat(gqs.getEffectivePower(gd, jaguar)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, jaguar)).isEqualTo(4);
    }

    @Test
    @DisplayName("Alacrian Jaguar does not get the attack bonus unless it was saddled when it attacked")
    void doesNotTriggerWhenNotSaddled() {
        Permanent jaguar = addCreatureReady(player1, new AlacrianJaguar());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, jaguar)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, jaguar)).isEqualTo(4);
    }

    @Test
    @DisplayName("Saddle cannot tap the Mount itself")
    void saddleNeedsAnotherCreature() {
        addCreatureReady(player1, new AlacrianJaguar());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough creature power");
    }

    @Test
    @DisplayName("A summoning-sick creature can pay the saddle cost")
    void summoningSickCreatureCanSaddle() {
        Permanent jaguar = addCreatureReady(player1, new AlacrianJaguar());
        Permanent helper = harness.addToBattlefieldAndReturn(player1, new AlacrianJaguar());

        harness.activateAbility(player1, 0, null, null);

        assertThat(helper.isTapped()).isTrue();
        assertThat(CrewHistory.isSaddled(gd.turnHistory(), jaguar.getId())).isFalse();

        harness.passBothPriorities();

        assertThat(CrewHistory.isSaddled(gd.turnHistory(), jaguar.getId())).isTrue();
        assertThat(jaguar.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Tapped creatures and opposing creatures cannot pay the saddle cost")
    void saddleRejectsIneligibleHelpers() {
        Permanent jaguar = addCreatureReady(player1, new AlacrianJaguar());
        Permanent tappedHelper = addCreatureReady(player1, new AlacrianJaguar());
        tappedHelper.tap();
        Permanent opposingHelper = addCreatureReady(player2, new AlacrianJaguar());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough creature power");

        assertThat(CrewHistory.isSaddled(gd.turnHistory(), jaguar.getId())).isFalse();
        assertThat(opposingHelper.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Becoming saddled after attackers are declared does not give the attack bonus")
    void checksSaddledAsAttackersAreDeclared() {
        Permanent jaguar = addCreatureReady(player1, new AlacrianJaguar());

        declareAttackers(player1, List.of(0));
        PermanentHistoryFixtures.saddled(gd, jaguar);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, jaguar)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, jaguar)).isEqualTo(4);
    }

    @Test
    @DisplayName("An already saddled Jaguar can be saddled again but gets the attack bonus only once")
    void saddlingAgainDoesNotIncreaseTheBonus() {
        Permanent jaguar = addCreatureReady(player1, new AlacrianJaguar());
        Permanent firstHelper = addCreatureReady(player1, new AlacrianJaguar());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        Permanent secondHelper = addCreatureReady(player1, new AlacrianJaguar());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(firstHelper.isTapped()).isTrue();
        assertThat(secondHelper.isTapped()).isTrue();
        assertThat(CrewHistory.isSaddled(gd.turnHistory(), jaguar.getId())).isTrue();

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, jaguar)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, jaguar)).isEqualTo(6);
        assertThat(gqs.getEffectivePower(gd, firstHelper)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, secondHelper)).isEqualTo(4);
    }

    @Test
    @DisplayName("Saddle cannot be activated while another ability is on the stack")
    void saddleRequiresEmptyStack() {
        addCreatureReady(player1, new AlacrianJaguar());
        addCreatureReady(player1, new AlacrianJaguar());
        harness.activateAbility(player1, 0, null, null);
        Permanent secondHelper = addCreatureReady(player1, new AlacrianJaguar());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(secondHelper.isTapped()).isFalse();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Saddle cannot be activated during combat")
    void saddleRequiresSorceryTiming() {
        Permanent jaguar = addCreatureReady(player1, new AlacrianJaguar());
        Permanent helper = addCreatureReady(player1, new AlacrianJaguar());
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(helper.isTapped()).isFalse();
        assertThat(CrewHistory.isSaddled(gd.turnHistory(), jaguar.getId())).isFalse();
    }
}
