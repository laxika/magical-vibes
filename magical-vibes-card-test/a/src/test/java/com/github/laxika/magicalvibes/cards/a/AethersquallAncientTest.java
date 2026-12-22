package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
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

@CardUsed({AethersquallAncient.class, GrizzlyBears.class, SerraAngel.class, GloriousAnthem.class, Unsummon.class,
        AcrobaticManeuver.class})
class AethersquallAncientTest extends BaseCardTest {

    @Test
    @DisplayName("Gives its controller three energy at the beginning of their upkeep")
    void gainsThreeEnergyAtBeginningOfUpkeep() {
        addCreatureReady(player1, new AethersquallAncient());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("Paying eight energy returns all other creatures but no noncreature permanent")
    void paysEightEnergyToReturnAllOtherCreatures() {
        Permanent ancient = addCreatureReady(player1, new AethersquallAncient());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new SerraAngel());
        harness.addToBattlefield(player1, new GloriousAnthem());
        gd.playerEnergyCounters.put(player1.getId(), 8);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ancient);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Serra Angel");
        harness.assertOnBattlefield(player1, "Glorious Anthem");
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertInHand(player2, "Serra Angel");
    }

    @Test
    @DisplayName("Can't be activated without energy")
    void cannotActivateWithoutEightEnergy() {
        addCreatureReady(player1, new AethersquallAncient());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("eight energy counters");
    }

    @Test
    @DisplayName("Can't be activated during an opponent's main phase")
    void canActivateOnlyAtSorcerySpeed() {
        addCreatureReady(player1, new AethersquallAncient());
        gd.playerEnergyCounters.put(player1.getId(), 8);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Gives no energy during an opponent's upkeep")
    void doesNotGainEnergyDuringOpponentsUpkeep() {
        addCreatureReady(player1, new AethersquallAncient());
        gd.playerEnergyCounters.put(player1.getId(), 5);

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(5);
    }

    @Test
    @DisplayName("Each Ancient the active player controls gives that player three energy")
    void multipleAncientsEachGiveTheirControllerEnergy() {
        addCreatureReady(player1, new AethersquallAncient());
        addCreatureReady(player1, new AethersquallAncient());
        addCreatureReady(player2, new AethersquallAncient());
        gd.playerEnergyCounters.put(player1.getId(), 2);
        gd.playerEnergyCounters.put(player2.getId(), 1);

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(8);
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Energy is paid on activation, and other Ancients return while the source stays")
    void paysEnergyImmediatelyAndReturnsOtherAncientsButNotSource() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new AethersquallAncient());
        harness.addToBattlefield(player1, new AethersquallAncient());
        harness.addToBattlefield(player2, new AethersquallAncient());
        gd.playerEnergyCounters.put(player1.getId(), 11);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        harness.assertOnBattlefield(player2, "Aethersquall Ancient");

        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(source);
        harness.assertNotOnBattlefield(player2, "Aethersquall Ancient");
        harness.assertInHand(player1, "Aethersquall Ancient");
        harness.assertInHand(player2, "Aethersquall Ancient");
    }

    @Test
    @DisplayName("Can't be activated while another ability is on the stack")
    void cannotActivateWithAnotherAbilityOnStack() {
        addCreatureReady(player1, new AethersquallAncient());
        gd.playerEnergyCounters.put(player1.getId(), 16);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(8);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Aethersquall Ancient");
    }

    @Test
    @DisplayName("Can't be activated during its controller's upkeep")
    void cannotActivateDuringOwnUpkeepEvenWithEnoughEnergy() {
        addCreatureReady(player1, new AethersquallAncient());
        gd.playerEnergyCounters.put(player1.getId(), 8);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(8);
    }

    @Test
    @DisplayName("Seven energy isn't enough to activate and isn't spent")
    void sevenEnergyIsInsufficientAndIsNotSpent() {
        addCreatureReady(player1, new AethersquallAncient());
        gd.playerEnergyCounters.put(player1.getId(), 7);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("eight energy counters");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(7);
        harness.assertOnBattlefield(player1, "Aethersquall Ancient");
    }

    @Test
    @DisplayName("Returns a creature to its owner's hand rather than its controller's")
    void returnsCreatureToOwnerRatherThanItsCurrentController() {
        Permanent source = addCreatureReady(player1, new AethersquallAncient());
        Permanent stolen = harness.addToBattlefieldAndReturn(player1, new AethersquallAncient());
        gd.stolenCreatures.put(stolen.getId(), player2.getId());
        gd.playerEnergyCounters.put(player1.getId(), 8);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(source);
        harness.assertInHand(player2, "Aethersquall Ancient");
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(stolen.getCard());
    }

    @Test
    @DisplayName("Still returns all other creatures after the source left the battlefield in response")
    void returnsOtherCreaturesAfterSourceLeft() {
        Permanent source = addCreatureReady(player1, new AethersquallAncient());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new SerraAngel());
        gd.playerEnergyCounters.put(player1.getId(), 8);
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, null);
        harness.castAndResolveInstant(player1, 0, source.getId());
        harness.assertNotOnBattlefield(player1, "Aethersquall Ancient");
        resolveAllTriggers();

        harness.assertInHand(player1, "Aethersquall Ancient");
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertInHand(player2, "Serra Angel");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Serra Angel");
    }

    @Test
    @DisplayName("Returns the source card too when it was flickered in response, because it is a new object")
    void returnsSourceThatReenteredAsNewObject() {
        Permanent source = addCreatureReady(player1, new AethersquallAncient());
        harness.addToBattlefield(player2, new SerraAngel());
        gd.playerEnergyCounters.put(player1.getId(), 8);
        harness.setHand(player1, List.of(new AcrobaticManeuver()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, null);
        harness.castAndResolveInstant(player1, 0, source.getId());
        assertThat(findPermanent(player1, "Aethersquall Ancient").getId()).isNotEqualTo(source.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Aethersquall Ancient");
        harness.assertInHand(player1, "Aethersquall Ancient");
        harness.assertInHand(player2, "Serra Angel");
    }

    @Test
    @DisplayName("The upkeep trigger still gives three energy after the source left the battlefield")
    void upkeepTriggerGivesEnergyAfterSourceLeft() {
        Permanent source = addCreatureReady(player1, new AethersquallAncient());
        harness.setHand(player1, List.of(new Unsummon()));

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, source.getId());
        harness.assertNotOnBattlefield(player1, "Aethersquall Ancient");
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(3);
    }
}
