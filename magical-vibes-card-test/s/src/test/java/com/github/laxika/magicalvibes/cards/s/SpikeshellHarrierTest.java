package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.d.DuskLegionDreadnought;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SpikeshellHarrier.class, GrizzlyBears.class, DuskLegionDreadnought.class})
class SpikeshellHarrierTest extends BaseCardTest {

    @Test
    @DisplayName("Returns the target and reduces its controller's speed when it is greater than each other player's")
    void returnsTargetCreatureAndReducesItsLeadingControllersSpeed() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        gd.playerSpeeds.put(player1.getId(), 2);
        gd.playerSpeeds.put(player2.getId(), 4);

        castHarrier(target.getId());

        harness.assertInHand(player2, "Grizzly Bears");
        assertThat(gd.playerSpeeds.get(player2.getId())).isEqualTo(3);
        harness.assertOnBattlefield(player1, "Spikeshell Harrier");
    }

    @Test
    @DisplayName("A tied speed isn't reduced")
    void returnsTargetVehicleWithoutReducingSpeedWhenItIsNotLeading() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new DuskLegionDreadnought());
        gd.playerSpeeds.put(player1.getId(), 4);
        gd.playerSpeeds.put(player2.getId(), 4);

        castHarrier(target.getId());

        harness.assertInHand(player2, "Dusk Legion Dreadnought");
        assertThat(gd.playerSpeeds.get(player2.getId())).isEqualTo(4);
    }

    @Test
    @DisplayName("Can't reduce the speed below 1")
    void doesNotReduceSpeedBelowOne() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        gd.playerSpeeds.put(player1.getId(), 0);
        gd.playerSpeeds.put(player2.getId(), 1);

        castHarrier(target.getId());

        assertThat(gd.playerSpeeds.get(player2.getId())).isEqualTo(1);
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Can't target a creature you control")
    void cannotTargetOwnCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new SpikeshellHarrier()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Returns the creature to its owner but reduces its controller's speed")
    void returnsCreatureToOwnerButReducesItsControllersSpeed() {
        SpikeshellHarrier stolenCreature = new SpikeshellHarrier();
        stolenCreature.setOwnerId(player1.getId());
        Permanent target = harness.addToBattlefieldAndReturn(player2, stolenCreature);
        gd.playerSpeeds.put(player1.getId(), 2);
        gd.playerSpeeds.put(player2.getId(), 4);

        castHarrier(target.getId());

        harness.assertInHand(player1, "Spikeshell Harrier");
        harness.assertNotInHand(player2, "Spikeshell Harrier");
        harness.assertNotOnBattlefield(player2, "Spikeshell Harrier");
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(2);
        assertThat(gd.playerSpeeds.get(player2.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("Does nothing when the target left before the ability resolves")
    void doesNotReduceSpeedWhenTargetLeavesBeforeTriggerResolves() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new SpikeshellHarrier());
        gd.playerSpeeds.put(player1.getId(), 2);
        gd.playerSpeeds.put(player2.getId(), 4);
        harness.setHand(player1, List.of(new SpikeshellHarrier()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.castCreature(player1, 0, 0, target.getId());
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        gd.playerBattlefields.get(player2.getId()).remove(target);
        gd.playerGraveyards.get(player2.getId()).add(target.getCard());

        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Spikeshell Harrier");
        harness.assertNotInHand(player2, "Spikeshell Harrier");
        assertThat(gd.playerSpeeds.get(player2.getId())).isEqualTo(4);
    }

    @Test
    @DisplayName("Compares the speeds as the ability resolves")
    void comparesCurrentSpeedsWhenTriggerResolves() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new SpikeshellHarrier());
        gd.playerSpeeds.put(player1.getId(), 2);
        gd.playerSpeeds.put(player2.getId(), 3);
        harness.setHand(player1, List.of(new SpikeshellHarrier()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.castCreature(player1, 0, 0, target.getId());
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        gd.playerSpeeds.put(player1.getId(), 3);

        resolveAllTriggers();

        harness.assertInHand(player2, "Spikeshell Harrier");
        assertThat(gd.playerSpeeds.get(player2.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("A player with no speed gets none")
    void returnsCreatureWithoutStartingOpponentsEngine() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new SpikeshellHarrier());
        gd.playerSpeeds.put(player1.getId(), 0);
        gd.playerSpeeds.put(player2.getId(), 0);

        castHarrier(target.getId());

        harness.assertInHand(player2, "Spikeshell Harrier");
        assertThat(gd.playerSpeeds.get(player2.getId())).isZero();
    }

    private void castHarrier(UUID targetId) {
        harness.setHand(player1, List.of(new SpikeshellHarrier()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.castCreature(player1, 0, 0, targetId);
        resolveAllTriggers();
    }
}
