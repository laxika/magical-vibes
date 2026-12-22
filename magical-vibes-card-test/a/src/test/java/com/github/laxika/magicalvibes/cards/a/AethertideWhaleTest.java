package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cloudshift;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AethertideWhale.class, Cloudshift.class})
class AethertideWhaleTest extends BaseCardTest {

    @Test
    @DisplayName("Its controller gets six energy counters when it enters")
    void entersWithSixEnergyCounters() {
        harness.setHand(player1, List.of(new AethertideWhale()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(6);
    }

    @Test
    @DisplayName("Paying four energy returns it to its owner's hand")
    void paysEnergyToReturnItselfToItsOwnersHand() {
        harness.addToBattlefield(player1, new AethertideWhale());
        gd.playerEnergyCounters.put(player1.getId(), 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        harness.assertNotOnBattlefield(player1, "Aethertide Whale");
        harness.assertInHand(player1, "Aethertide Whale");
    }

    @Test
    @DisplayName("The ability can't be activated with only three energy counters")
    void cannotActivateWithoutFourEnergyCounters() {
        harness.addToBattlefield(player1, new AethertideWhale());
        gd.playerEnergyCounters.put(player1.getId(), 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("four energy counters");
    }

    @Test
    @DisplayName("Energy is paid on activation, which is legal while it is tapped and summoning sick")
    void paysEnergyImmediatelyAndCanActivateWhileTappedAndSummoningSick() {
        Permanent whale = harness.addToBattlefieldAndReturn(player1, new AethertideWhale());
        whale.tap();
        gd.playerEnergyCounters.put(player1.getId(), 6);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        harness.assertOnBattlefield(player1, "Aethertide Whale");
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.passBothPriorities();

        harness.assertInHand(player1, "Aethertide Whale");
        harness.assertNotOnBattlefield(player1, "Aethertide Whale");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("A stolen Whale uses its controller's energy and returns to its owner's hand")
    void returnsToOwnersHandUsingControllersEnergy() {
        harness.setHand(player1, List.of());
        AethertideWhale card = new AethertideWhale();
        card.setOwnerId(player2.getId());
        Permanent whale = harness.addToBattlefieldAndReturn(player1, card);
        gd.stolenCreatures.put(whale.getId(), player2.getId());
        gd.playerEnergyCounters.put(player1.getId(), 4);
        gd.playerEnergyCounters.put(player2.getId(), 7);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Aethertide Whale");
        harness.assertInHand(player2, "Aethertide Whale");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(7);
    }

    @Test
    @DisplayName("The enters ability still gives six energy after the Whale has returned to hand")
    void entryTriggerStillAddsSixEnergyAfterWhaleReturnsToHand() {
        gd.playerEnergyCounters.put(player1.getId(), 5);
        harness.enterBattlefieldAndReturn(player1, new AethertideWhale());

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(5);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertInHand(player1, "Aethertide Whale");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);

        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(7);
    }

    @Test
    @DisplayName("Two activations each cost four energy but return the Whale only once")
    void multipleActivationsPaySeparatelyButReturnWhaleOnlyOnce() {
        harness.setHand(player1, List.of());
        harness.addToBattlefield(player1, new AethertideWhale());
        gd.playerEnergyCounters.put(player1.getId(), 8);

        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Aethertide Whale");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertInHand(player1, "Aethertide Whale");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
    }

    @Test
    @DisplayName("A Whale blinked in response is a new object that the earlier activation doesn't return")
    void activationDoesNotReturnWhaleBlinkedInResponse() {
        harness.setHand(player1, List.of(new Cloudshift()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        Permanent whale = harness.addToBattlefieldAndReturn(player1, new AethertideWhale());
        gd.playerEnergyCounters.put(player1.getId(), 4);

        harness.activateAbility(player1, 0, null, null);
        harness.castAndResolveInstant(player1, 0, whale.getId());
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Aethertide Whale");
        harness.assertNotInHand(player1, "Aethertide Whale");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(6);
    }
}
