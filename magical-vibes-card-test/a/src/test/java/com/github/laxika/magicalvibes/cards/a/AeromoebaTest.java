package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LightningSpear;
import com.github.laxika.magicalvibes.cards.u.UnholyHeat;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Aeromoeba.class, LightningSpear.class, UnholyHeat.class})
class AeromoebaTest extends BaseCardTest {

    @Test
    void discardingSwitchesPowerAndToughnessUntilEndOfTurn() {
        Permanent aeromoeba = addReadyAeromoeba();
        harness.setHand(player1, List.of(new Aeromoeba()));

        activateAndDiscard();

        assertThat(gqs.getEffectivePower(gd, aeromoeba)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, aeromoeba)).isEqualTo(2);
        harness.assertInGraveyard(player1, "Aeromoeba");
    }

    @Test
    void switchedPowerAndToughnessWearOffAtEndOfTurn() {
        Permanent aeromoeba = addReadyAeromoeba();
        harness.setHand(player1, List.of(new Aeromoeba()));

        activateAndDiscard();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, aeromoeba)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, aeromoeba)).isEqualTo(4);
    }

    @Test
    void cannotActivateWithoutACardToDiscard() {
        Permanent aeromoeba = addReadyAeromoeba();
        harness.setHand(player1, List.of());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gqs.getEffectivePower(gd, aeromoeba)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, aeromoeba)).isEqualTo(4);
    }

    @Test
    void canActivateWhileSummoningSickBecauseAbilityDoesNotTap() {
        prepareAeromoebaActivation();
        Permanent aeromoeba = harness.addToBattlefieldAndReturn(player1, new Aeromoeba());
        harness.setHand(player1, List.of(new Aeromoeba()));

        activateAndDiscard();

        assertThat(gqs.getEffectivePower(gd, aeromoeba)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, aeromoeba)).isEqualTo(2);
    }

    @Test
    void discardIsPaidBeforeTheSwitchResolves() {
        Permanent aeromoeba = addReadyAeromoeba();
        harness.setHand(player1, List.of(new Aeromoeba()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Aeromoeba");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, aeromoeba)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, aeromoeba)).isEqualTo(4);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, aeromoeba)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, aeromoeba)).isEqualTo(2);
    }

    @Test
    void successiveActivationsSwitchBackAndThenSwitchAgain() {
        Permanent aeromoeba = addReadyAeromoeba();
        harness.setHand(player1, List.of(new Aeromoeba(), new Aeromoeba(), new Aeromoeba()));

        activateAndDiscard();
        activateAndDiscard();

        assertThat(gqs.getEffectivePower(gd, aeromoeba)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, aeromoeba)).isEqualTo(4);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);

        activateAndDiscard();

        assertThat(gqs.getEffectivePower(gd, aeromoeba)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, aeromoeba)).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
    }

    @Test
    void canActivateWhileTappedOnOpponentsTurn() {
        Permanent aeromoeba = addReadyAeromoeba();
        aeromoeba.tap();
        harness.setHand(player1, List.of(new Aeromoeba()));
        harness.forceActivePlayer(player2);

        activateAndDiscard();

        assertThat(gqs.getEffectivePower(gd, aeromoeba)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, aeromoeba)).isEqualTo(2);
        assertThat(aeromoeba.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A power bonus gained after the switch raises toughness instead")
    void powerBonusAfterSwitchRaisesToughness() {
        Permanent aeromoeba = addReadyAeromoeba();
        harness.setHand(player1, List.of(new Aeromoeba()));

        activateAndDiscard();
        Permanent spear = harness.addToBattlefieldAndReturn(player1, new LightningSpear());
        spear.setAttachedTo(aeromoeba.getId());

        assertThat(gqs.getEffectivePower(gd, aeromoeba)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, aeromoeba)).isEqualTo(3);
    }

    @Test
    @DisplayName("Nonlethal damage already marked becomes lethal when the switch lowers toughness")
    void markedDamageBecomesLethalAfterSwitch() {
        Permanent aeromoeba = addReadyAeromoeba();
        harness.setHand(player1, List.of(new UnholyHeat(), new LightningSpear()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, aeromoeba.getId());
        harness.assertOnBattlefield(player1, "Aeromoeba");

        activateAndDiscard();

        harness.assertNotOnBattlefield(player1, "Aeromoeba");
        harness.assertInGraveyard(player1, "Aeromoeba");
    }

    @Test
    @DisplayName("Only the Aeromoeba whose ability was activated is switched")
    void switchesOnlyTheActivatedCreature() {
        Permanent activated = addReadyAeromoeba();
        Permanent other = addCreatureReady(player1, new Aeromoeba());
        harness.setHand(player1, List.of(new LightningSpear()));

        activateAndDiscard();

        assertThat(gqs.getEffectivePower(gd, activated)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, activated)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(4);
    }

    private Permanent addReadyAeromoeba() {
        prepareAeromoebaActivation();
        return addCreatureReady(player1, new Aeromoeba());
    }

    private void prepareAeromoebaActivation() {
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
