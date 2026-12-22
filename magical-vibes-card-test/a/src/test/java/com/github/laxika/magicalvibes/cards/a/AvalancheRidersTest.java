package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Confiscate;
import com.github.laxika.magicalvibes.cards.g.GhituEncampment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvalancheRiders.class, GhituEncampment.class, Confiscate.class})
class AvalancheRidersTest extends BaseCardTest {

    /** An echo payer is asked only while they could possibly pay (CR 118.3, 608.2d): each player gets a mana source. */
    @BeforeEach
    void giveEchoPayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    @Test
    @DisplayName("Entering the battlefield destroys a target land")
    void etbDestroysTargetLand() {
        harness.addToBattlefield(player2, new GhituEncampment());
        castAndResolveAvalancheRiders(harness.getPermanentId(player2, "Ghitu Encampment"));

        harness.assertOnBattlefield(player1, "Avalanche Riders");
        harness.assertNotOnBattlefield(player2, "Ghitu Encampment");
        harness.assertInGraveyard(player2, "Ghitu Encampment");
    }

    @Test
    @DisplayName("Cannot target a creature")
    void cannotTargetCreature() {
        harness.addToBattlefield(player2, new AvalancheRiders());
        harness.setHand(player1, List.of(new AvalancheRiders()));
        addCastMana();

        UUID creatureId = harness.getPermanentId(player2, "Avalanche Riders");
        assertThatThrownBy(() -> harness.castCreature(player1, 0, 0, creatureId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("land");
    }

    @Test
    @DisplayName("Haste allows Avalanche Riders to attack immediately")
    void hasteAllowsAttackingImmediately() {
        harness.addToBattlefield(player2, new GhituEncampment());
        castAndResolveAvalancheRiders(harness.getPermanentId(player2, "Ghitu Encampment"));

        declareAttackers(List.of(0));
        resolveCombat();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Echo does not trigger during the opponent's upkeep")
    void echoDoesNotTriggerDuringOpponentsUpkeep() {
        harness.addToBattlefield(player2, new GhituEncampment());
        castAndResolveAvalancheRiders(harness.getPermanentId(player2, "Ghitu Encampment"));

        advanceToUpkeep(player2);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Avalanche Riders");
    }

    @Test
    @DisplayName("Declining echo sacrifices Avalanche Riders")
    void decliningEchoSacrificesAvalancheRiders() {
        harness.addToBattlefield(player2, new GhituEncampment());
        castAndResolveAvalancheRiders(harness.getPermanentId(player2, "Ghitu Encampment"));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Avalanche Riders");
        harness.assertInGraveyard(player1, "Avalanche Riders");
    }

    @Test
    @DisplayName("Paying echo keeps Avalanche Riders and echo does not trigger again")
    void payingEchoKeepsAvalancheRidersAndIsOneShot() {
        harness.addToBattlefield(player2, new GhituEncampment());
        castAndResolveAvalancheRiders(harness.getPermanentId(player2, "Ghitu Encampment"));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Avalanche Riders");

        advanceToUpkeep(player1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Avalanche Riders");
    }

    @Test
    @DisplayName("Echo still applies when Avalanche Riders enters with no lands available")
    void echoAppliesWithoutAnyLandTargets() {
        harness.enterBattlefieldAndReturn(player1, new AvalancheRiders());
        resolveAllTriggers();

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Avalanche Riders");
        harness.assertInGraveyard(player1, "Avalanche Riders");
    }

    @Test
    @DisplayName("Echo still applies when the land-destruction target leaves before resolution")
    void echoAppliesWhenLandDestructionTriggerFizzles() {
        harness.addToBattlefield(player2, new GhituEncampment());
        UUID landId = harness.getPermanentId(player2, "Ghitu Encampment");
        harness.setHand(player1, List.of(new AvalancheRiders()));
        addCastMana();
        harness.castCreature(player1, 0, 0, landId);
        harness.passBothPriorities();

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToHand(gd, findPermanent(player2, "Ghitu Encampment")));
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Avalanche Riders");
        harness.assertInHand(player2, "Ghitu Encampment");

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Avalanche Riders");
        harness.assertInGraveyard(player1, "Avalanche Riders");
    }

    @Test
    @DisplayName("Can destroy a land its own controller controls")
    void etbCanDestroyOwnLand() {
        harness.addToBattlefield(player1, new GhituEncampment());
        castAndResolveAvalancheRiders(harness.getPermanentId(player1, "Ghitu Encampment"));

        harness.assertOnBattlefield(player1, "Avalanche Riders");
        harness.assertNotOnBattlefield(player1, "Ghitu Encampment");
        harness.assertInGraveyard(player1, "Ghitu Encampment");
    }

    @Test
    @DisplayName("Accepting echo without red mana sacrifices Avalanche Riders")
    void acceptingEchoWithoutRedManaSacrificesIt() {
        harness.addToBattlefield(player2, new GhituEncampment());
        castAndResolveAvalancheRiders(harness.getPermanentId(player2, "Ghitu Encampment"));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Avalanche Riders");
        harness.assertInGraveyard(player1, "Avalanche Riders");
    }

    @Test
    @DisplayName("No echo ability goes on the stack at the upkeep after echo was paid")
    void paidEchoPutsNothingOnTheStackLater() {
        harness.addToBattlefield(player2, new GhituEncampment());
        castAndResolveAvalancheRiders(harness.getPermanentId(player2, "Ghitu Encampment"));
        payEcho();

        advanceToUpkeep(player2);
        assertThat(gd.stack).isEmpty();
        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Avalanche Riders");
    }

    @Test
    @CardUsed({AvalancheRiders.class, GhituEncampment.class, Confiscate.class})
    @DisplayName("A player who gains control of Avalanche Riders owes echo even though its first controller paid it")
    void echoTriggersForNewControllerAfterItWasPaid() {
        harness.addToBattlefield(player2, new GhituEncampment());
        castAndResolveAvalancheRiders(harness.getPermanentId(player2, "Ghitu Encampment"));
        payEcho();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Confiscate()));
        harness.addMana(player2, ManaColor.BLUE, 6);
        harness.castEnchantment(player2, 0, harness.getPermanentId(player1, "Avalanche Riders"));
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Avalanche Riders");

        advanceToUpkeep(player2);
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertNotOnBattlefield(player2, "Avalanche Riders");
        harness.assertInGraveyard(player1, "Avalanche Riders");
    }

    private void payEcho() {
        advanceToUpkeep(player1);
        resolveAllTriggers();
        addCastMana();
        harness.handleMayAbilityChosen(player1, true);
        harness.assertOnBattlefield(player1, "Avalanche Riders");
    }

    private void castAndResolveAvalancheRiders(UUID targetId) {
        harness.setHand(player1, List.of(new AvalancheRiders()));
        addCastMana();
        harness.castCreature(player1, 0, 0, targetId);
        harness.passBothPriorities();
        resolveAllTriggers();
    }

    private void addCastMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 1);
    }
}
