package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.ForceSpike;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BloodPet.class, ForceSpike.class, GrizzlyBears.class})
class BloodPetTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing Blood Pet adds one black mana immediately")
    void activateAbilityAddsBlackManaImmediately() {
        addCreatureReady(player1, new BloodPet());

        harness.activateAbility(player1, 0, null, null);

        // The creature is sacrificed to the graveyard
        harness.assertNotOnBattlefield(player1, "Blood Pet");
        harness.assertInGraveyard(player1, "Blood Pet");

        // Mana ability resolves immediately — no stack entry
        assertThat(gd.stack).isEmpty();

        // One black mana in the pool
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Blood Pet can be sacrificed for mana even with summoning sickness")
    void canActivateWithSummoningSickness() {
        harness.addToBattlefield(player1, new BloodPet());

        harness.activateAbility(player1, 0, null, null);

        harness.assertNotOnBattlefield(player1, "Blood Pet");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
    }

    @Test
    @DisplayName("Tapped Blood Pet can still be sacrificed for mana")
    void canActivateWhileTapped() {
        harness.addToBattlefieldAndReturn(player1, new BloodPet()).tap();

        harness.activateAbility(player1, 0, null, null);

        harness.assertNotOnBattlefield(player1, "Blood Pet");
        harness.assertInGraveyard(player1, "Blood Pet");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Blood Pet's mana can pay for another Blood Pet")
    void producedManaCanPayForCreatureSpell() {
        harness.addToBattlefield(player1, new BloodPet());
        harness.setHand(player1, List.of(new BloodPet()));

        harness.activateAbility(player1, 0, null, null);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Blood Pet");
        harness.assertInGraveyard(player1, "Blood Pet");
        harness.assertNotInHand(player1, "Blood Pet");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("With Blood Pet as their only mana, a player is asked to pay for Force Spike and may sacrifice it to pay")
    void canBeSacrificedToPayForceSpike() {
        harness.addToBattlefield(player1, new BloodPet());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.setHand(player2, List.of(new ForceSpike()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, bears.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        gs.activateAbility(gd, player1, 0, null, null, null, null, null, null, null, null);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Blood Pet");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
