package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Confiscate;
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

@CardUsed({Acridian.class, Confiscate.class})
class AcridianTest extends BaseCardTest {

    /** An echo payer is asked only while they could possibly pay (CR 118.3, 608.2d): each player gets a mana source. */
    @BeforeEach
    void giveEchoPayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    @Test
    @DisplayName("Entering the battlefield does not put an echo ability on the stack")
    void enteringDoesNotTriggerEcho() {
        harness.castFromHand(player1, new Acridian(), "{1}{G}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Acridian");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Declining echo sacrifices Acridian even when its cost could be paid")
    void decliningPayableEchoSacrificesAcridianWithoutSpendingMana() {
        castAndResolveAcridian();

        advanceToUpkeep(player1);
        resolveAllTriggers();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.withAutoStop(TurnStep.UPKEEP, () -> harness.handleMayAbilityChosen(player1, false));

        harness.assertNotOnBattlefield(player1, "Acridian");
        harness.assertInGraveyard(player1, "Acridian");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining echo sacrifices Acridian at its next upkeep")
    void decliningEchoSacrificesAcridian() {
        castAndResolveAcridian();

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Acridian");
        harness.assertInGraveyard(player1, "Acridian");
    }

    @Test
    @DisplayName("Paying echo keeps Acridian and echo does not trigger again")
    void payingEchoKeepsAcridianAndIsOneShot() {
        castAndResolveAcridian();

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Acridian");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();

        advanceToUpkeep(player1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Acridian");
    }

    @Test
    @DisplayName("Echo does not trigger during an opponent's upkeep")
    void echoDoesNotTriggerDuringOpponentsUpkeep() {
        castAndResolveAcridian();

        advanceToUpkeep(player2);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Acridian");
    }

    @Test
    @DisplayName("An opponent's upkeep does not use up the echo that is due at its controller's next upkeep")
    void echoStillTriggersAfterOpponentsUpkeep() {
        castAndResolveAcridian();

        advanceToUpkeep(player2);
        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Acridian");
        harness.assertInGraveyard(player1, "Acridian");
    }

    @Test
    @CardUsed({Acridian.class, Confiscate.class})
    @DisplayName("A player who gains control of Acridian owes echo even though its first controller paid it")
    void echoTriggersForNewControllerAfterItWasPaid() {
        castAndResolveAcridian();
        advanceToUpkeep(player1);
        resolveAllTriggers();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);
        Permanent acridian = findPermanent(player1, "Acridian");

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Confiscate()));
        harness.addMana(player2, ManaColor.BLUE, 6);
        harness.castEnchantment(player2, 0, acridian.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Acridian");

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertNotOnBattlefield(player2, "Acridian");
        harness.assertInGraveyard(player1, "Acridian");
    }

    private void castAndResolveAcridian() {
        harness.castFromHand(player1, new Acridian(), "{1}{G}");
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Acridian");
    }
}
