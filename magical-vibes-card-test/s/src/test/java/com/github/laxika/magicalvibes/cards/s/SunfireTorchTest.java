package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SunfireTorch.class, GrizzlyBears.class})
class SunfireTorchTest extends BaseCardTest {

    @Test
    @DisplayName("Equipped creature gets +1/+0")
    void equippedCreatureGetsBoost() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        attachTorch(player1, bears);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Attacking can sacrifice the Torch and deal 2 damage after choosing the reflexive target")
    void attackTriggerSacrificesTorchAndDealsDamage() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent torch = attachTorch(player1, bears);

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.assertInGraveyard(player1, "Sunfire Torch");
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(torch);
        assertThat(gd.interaction.permanentChoiceContext())
                .isInstanceOf(PermanentChoiceContext.AttackTriggerTarget.class);
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Sunfire Torch");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Declining the attack trigger keeps the Torch attached")
    void decliningKeepsTorchAttached() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent torch = attachTorch(player1, bears);

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Sunfire Torch");
        assertThat(torch.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    private Permanent attachTorch(Player player, Permanent host) {
        Permanent torch = harness.addToBattlefieldAndReturn(player, new SunfireTorch());
        torch.setAttachedTo(host.getId());
        return torch;
    }

    @Test
    @DisplayName("Equip pays one mana and attaches to a creature you control")
    void equipPaysOneManaAndAttachesToControlledCreature() {
        Permanent torch = harness.addToBattlefieldAndReturn(player1, new SunfireTorch());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(torch.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The reflexive 2 damage can kill a creature")
    void reflexiveDamageCanKillACreature() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        attachTorch(player1, bears);

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Sunfire Torch");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The Torch that granted the trigger is sacrificed even after it moved to another creature")
    void attackTriggerCanSacrificeTorchAfterItMovesToAnotherCreature() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent torch = attachTorch(player1, attacker);

        declareAttackers(player1, List.of(0));
        torch.setAttachedTo(otherCreature.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(torch);
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();
        harness.assertInGraveyard(player1, "Sunfire Torch");
        // 2 from the reflexive ability, 2 combat damage from the attacker as the game passes on.
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Each Torch's trigger sacrifices only the Torch that granted it")
    void eachAttackTriggerCanSacrificeOnlyTheTorchThatGrantedIt() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent first = attachTorch(player1, attacker);
        Permanent second = attachTorch(player1, attacker);

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent == first || permanent == second)
                .hasSize(1);
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, false);
            resolveAllTriggers();
        }

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Sunfire Torch"))
                .hasSize(1);
        harness.assertInGraveyard(player1, "Sunfire Torch");
    }
}
