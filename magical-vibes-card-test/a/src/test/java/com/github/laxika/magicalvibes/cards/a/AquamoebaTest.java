package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.StrengthOfIsolation;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Aquamoeba.class, StrengthOfIsolation.class})
class AquamoebaTest extends BaseCardTest {

    @Test
    @DisplayName("Discarding a card switches power and toughness")
    void discardingSwitchesPowerAndToughnessUntilEndOfTurn() {
        Permanent aquamoeba = addReadyAquamoeba();
        harness.setHand(player1, List.of(new Aquamoeba()));

        activateAndDiscard();

        assertThat(gqs.getEffectivePower(gd, aquamoeba)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, aquamoeba)).isEqualTo(1);
        harness.assertInGraveyard(player1, "Aquamoeba");
    }

    @Test
    @DisplayName("The switch wears off at end of turn")
    void switchedPowerAndToughnessWearOffAtEndOfTurn() {
        Permanent aquamoeba = addReadyAquamoeba();
        harness.setHand(player1, List.of(new Aquamoeba()));

        activateAndDiscard();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, aquamoeba)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, aquamoeba)).isEqualTo(3);
    }

    @Test
    @DisplayName("Cannot activate with no card in hand to discard")
    void cannotActivateWithoutACardToDiscard() {
        Permanent aquamoeba = addReadyAquamoeba();
        harness.setHand(player1, List.of());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gqs.getEffectivePower(gd, aquamoeba)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, aquamoeba)).isEqualTo(3);
    }

    @Test
    @DisplayName("Can activate while summoning sick because the cost has no tap symbol")
    void canActivateWhileSummoningSickBecauseAbilityDoesNotTap() {
        Permanent aquamoeba = addAquamoeba();
        harness.setHand(player1, List.of(new Aquamoeba()));

        activateAndDiscard();

        assertThat(gqs.getEffectivePower(gd, aquamoeba)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, aquamoeba)).isEqualTo(1);
    }

    @Test
    @DisplayName("The discard is paid as a cost before the switch resolves")
    void discardIsPaidBeforeTheAbilityResolves() {
        Permanent aquamoeba = addReadyAquamoeba();
        harness.setHand(player1, List.of(new Aquamoeba()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Aquamoeba");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, aquamoeba)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, aquamoeba)).isEqualTo(3);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, aquamoeba)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, aquamoeba)).isEqualTo(1);
    }

    @Test
    @DisplayName("Activating twice returns the original power and toughness")
    void twoActivationsSwitchPowerAndToughnessBack() {
        Permanent aquamoeba = addReadyAquamoeba();
        harness.setHand(player1, List.of(new Aquamoeba(), new Aquamoeba()));

        activateAndDiscard();
        activateAndDiscard();

        assertThat(gqs.getEffectivePower(gd, aquamoeba)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, aquamoeba)).isEqualTo(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Can activate while tapped during an opponent's turn")
    void canActivateWhileTappedOnOpponentsTurn() {
        Permanent aquamoeba = addReadyAquamoeba();
        aquamoeba.tap();
        harness.setHand(player1, List.of(new Aquamoeba()));
        harness.forceActivePlayer(player2);
        harness.ensurePriority(player1);

        activateAndDiscard();

        assertThat(gqs.getEffectivePower(gd, aquamoeba)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, aquamoeba)).isEqualTo(1);
        assertThat(aquamoeba.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A +1/+2 bonus gained after the switch is applied before the switch")
    void bonusGainedAfterSwitchIsSwitchedToo() {
        Permanent aquamoeba = addReadyAquamoeba();
        harness.setHand(player1, List.of(new Aquamoeba()));

        activateAndDiscard();
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new StrengthOfIsolation());
        aura.setAttachedTo(aquamoeba.getId());

        assertThat(gqs.getEffectivePower(gd, aquamoeba)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, aquamoeba)).isEqualTo(2);
    }

    @Test
    @DisplayName("Nonlethal damage already marked becomes lethal when the switch lowers toughness")
    void markedDamageBecomesLethalAfterSwitch() {
        Permanent aquamoeba = addReadyAquamoeba();
        aquamoeba.setMarkedDamage(2);
        harness.setHand(player1, List.of(new StrengthOfIsolation(), new Aquamoeba()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 1);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(aquamoeba);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(aquamoeba);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(aquamoeba.getCard());
    }

    @Test
    @DisplayName("Only the Aquamoeba whose ability was activated is switched")
    void switchesOnlyTheActivatedCreature() {
        Permanent activated = addReadyAquamoeba();
        Permanent other = addCreatureReady(player1, new Aquamoeba());
        harness.setHand(player1, List.of(new Aquamoeba()));

        activateAndDiscard();

        assertThat(gqs.getEffectivePower(gd, activated)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, activated)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(3);
    }

    private Permanent addReadyAquamoeba() {
        prepareAquamoebaActivation();
        return addCreatureReady(player1, new Aquamoeba());
    }

    private Permanent addAquamoeba() {
        prepareAquamoebaActivation();
        return harness.addToBattlefieldAndReturn(player1, new Aquamoeba());
    }

    private void prepareAquamoebaActivation() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void activateAndDiscard() {
        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
    }
}
