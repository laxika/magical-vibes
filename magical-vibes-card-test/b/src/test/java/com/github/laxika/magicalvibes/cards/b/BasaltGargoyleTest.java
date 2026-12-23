package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.m.MomentaryBlink;
import com.github.laxika.magicalvibes.cards.w.WordOfSeizing;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BasaltGargoyle.class, MomentaryBlink.class, WordOfSeizing.class})
class BasaltGargoyleTest extends BaseCardTest {

    /** An echo payer is asked only while they could possibly pay (CR 118.3, 608.2d): each player gets a mana source. */
    @BeforeEach
    void giveEchoPayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    @Test
    @DisplayName("The red ability gives Basalt Gargoyle +0/+1 until end of turn")
    void redAbilityBoostsToughnessUntilEndOfTurn() {
        Permanent gargoyle = harness.addToBattlefieldAndReturn(player1, new BasaltGargoyle());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, gargoyle)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, gargoyle)).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, gargoyle)).isZero();
    }

    @Test
    @DisplayName("The red ability can be activated repeatedly and its boosts stack")
    void redAbilityBoostsStack() {
        Permanent gargoyle = harness.addToBattlefieldAndReturn(player1, new BasaltGargoyle());
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, gargoyle)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, gargoyle)).isEqualTo(2);
    }

    @Test
    @DisplayName("Declining echo sacrifices Basalt Gargoyle at its next upkeep")
    void decliningEchoSacrificesGargoyle() {
        castAndResolveGargoyle();

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Basalt Gargoyle");
        harness.assertInGraveyard(player1, "Basalt Gargoyle");
    }

    @Test
    @DisplayName("Paying echo keeps Basalt Gargoyle and echo does not trigger again")
    void payingEchoKeepsGargoyleAndIsOneShot() {
        castAndResolveGargoyle();

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Basalt Gargoyle");

        advanceToUpkeep(player1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Basalt Gargoyle");
    }

    @Test
    @DisplayName("Echo waits through the opponent's upkeep")
    void echoWaitsForControllersUpkeep() {
        castAndResolveGargoyle();

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Basalt Gargoyle");

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Basalt Gargoyle");
        harness.assertInGraveyard(player1, "Basalt Gargoyle");
    }

    @Test
    @DisplayName("A tapped, summoning-sick Gargoyle can activate its toughness ability")
    void toughnessAbilityDoesNotRequireTappingOrHaste() {
        Permanent gargoyle = harness.addToBattlefieldAndReturn(player1, new BasaltGargoyle());
        gargoyle.tap();
        gargoyle.setSummoningSick(true);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(PermanentGrants.toughnessBoostOf(gd, gargoyle)).isZero();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, gargoyle)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, gargoyle)).isEqualTo(1);
        assertThat(gargoyle.isTapped()).isTrue();
    }
    @Test
    @DisplayName("Echo does not create an enters-the-battlefield trigger")
    void enteringDoesNotPutEchoRegistrationOnStack() {
        harness.castFromHand(player1, new BasaltGargoyle(), "{2}{R}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Basalt Gargoyle");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Paying echo spends {2}{R} and leaves no echo ability for the following upkeep")
    void payingEchoSpendsManaAndLeavesNoLaterTrigger() {
        castAndResolveGargoyle();
        advanceToUpkeep(player1);
        payEcho();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Basalt Gargoyle");
    }

    @Test
    @CardUsed({BasaltGargoyle.class, WordOfSeizing.class})
    @DisplayName("Echo is owed again after an opponent briefly gained control of a Gargoyle whose echo was paid")
    void echoIsOwedAgainAfterControlReturns() {
        castAndResolveGargoyle();
        advanceToUpkeep(player1);
        payEcho();

        harness.setHand(player2, List.of(new WordOfSeizing()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Basalt Gargoyle"));
        harness.assertOnBattlefield(player2, "Basalt Gargoyle");

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Basalt Gargoyle");

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        harness.assertInGraveyard(player1, "Basalt Gargoyle");
    }

    @Test
    @CardUsed({BasaltGargoyle.class, MomentaryBlink.class})
    @DisplayName("A Gargoyle blinked in response to echo isn't sacrificed to it but owes echo at the next upkeep")
    void blinkInResponseToEchoMakesANewObject() {
        castAndResolveGargoyle();
        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new MomentaryBlink()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Basalt Gargoyle"));
        resolveAllTriggers();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, false);
        }
        harness.assertOnBattlefield(player1, "Basalt Gargoyle");

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        harness.assertInGraveyard(player1, "Basalt Gargoyle");
    }

    private void payEcho() {
        resolveAllTriggers();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.handleMayAbilityChosen(player1, true);
    }

    private void castAndResolveGargoyle() {
        harness.castFromHand(player1, new BasaltGargoyle(), "{2}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
