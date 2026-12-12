package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KuldothaFlamefiend.class, Ornithopter.class, GrizzlyBears.class})
class KuldothaFlamefiendTest extends BaseCardTest {

    @BeforeEach
    void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    private void castFlamefiend() {
        harness.setHand(player1, List.of(new KuldothaFlamefiend()));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.castCreature(player1, 0);
    }

    @Test
    @DisplayName("Sacrificing the only artifact deals all 4 damage to the one target")
    void sacrificingDealsDamageToTarget() {
        harness.addToBattlefield(player1, new Ornithopter());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.declareDivision(Map.of(bears.getId(), 4));
        castFlamefiend();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Ornithopter");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Declining to sacrifice deals no damage and keeps the artifact")
    void decliningDealsNoDamage() {
        harness.addToBattlefield(player1, new Ornithopter());
        harness.declareDivision(Map.of(player2.getId(), 4));
        castFlamefiend();
        resolveAllTriggers();

        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player1, "Ornithopter");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("With no artifact to sacrifice nothing is asked and no damage is dealt")
    void noArtifactDealsNoDamage() {
        harness.declareDivision(Map.of(player2.getId(), 4));
        castFlamefiend();
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The damage is divided among several creatures as announced")
    void damageIsDividedAmongCreatures() {
        harness.addToBattlefield(player1, new Ornithopter());
        Permanent enemyOrnithopter = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.declareDivision(Map.of(enemyOrnithopter.getId(), 2, bears.getId(), 2));
        castFlamefiend();
        resolveAllTriggers();

        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player2, "Ornithopter");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The damage may be divided between a creature and a player")
    void damageIsDividedBetweenCreatureAndPlayer() {
        harness.addToBattlefield(player1, new Ornithopter());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.declareDivision(Map.of(bears.getId(), 2, player2.getId(), 2));
        castFlamefiend();
        resolveAllTriggers();

        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Targets and division are announced as the ability goes on the stack, before the sacrifice is chosen")
    void targetsAndDivisionAreAnnouncedOnTheStack() {
        harness.addToBattlefield(player1, new Ornithopter());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castFlamefiend();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), player2.getId()));
        harness.handleListChoice(player1, "1");
        harness.handleListChoice(player1, "3");

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getDamageAssignments())
                .containsExactlyInAnyOrderEntriesOf(Map.of(bears.getId(), 1, player2.getId(), 3));
        harness.assertOnBattlefield(player1, "Ornithopter");

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Ornithopter");
        assertThat(bears.getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("At most 4 targets may be chosen, as each must be assigned at least 1 damage")
    void eachTargetGetsAtLeastOneDamage() {
        harness.addToBattlefield(player1, new Ornithopter());
        List<Permanent> creatures = List.of(
                harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()),
                harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()),
                harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()),
                harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()));
        castFlamefiend();
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice choice =
                (PendingInteraction.MultiPermanentChoice) gd.interaction.activeInteraction();
        assertThat(choice.maxCount()).isEqualTo(4);
        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(
                creatures.get(0).getId(), creatures.get(1).getId(), creatures.get(2).getId(),
                creatures.get(3).getId(), player2.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Choosing no targets still lets an artifact be sacrificed, for no damage")
    void noTargetsStillAllowsSacrifice() {
        harness.addToBattlefield(player1, new Ornithopter());
        harness.declareDivision(Map.of());
        castFlamefiend();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Ornithopter");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A target that became illegal doesn't get its share, and the rest isn't redistributed")
    void illegalTargetLosesItsShare() {
        harness.addToBattlefield(player1, new Ornithopter());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.declareDivision(Map.of(bears.getId(), 3, player2.getId(), 1));
        castFlamefiend();
        harness.passBothPriorities();

        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bears);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Ornithopter");
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("With every target illegal the ability doesn't resolve, so nothing is sacrificed")
    void allTargetsIllegalDoesNotResolve() {
        harness.addToBattlefield(player1, new Ornithopter());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.declareDivision(Map.of(bears.getId(), 4));
        castFlamefiend();
        harness.passBothPriorities();

        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bears);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertOnBattlefield(player1, "Ornithopter");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The ability still deals its damage after this creature has left the battlefield")
    void sourceLeftStillDealsDamage() {
        harness.addToBattlefield(player1, new Ornithopter());
        harness.declareDivision(Map.of(player2.getId(), 4));
        castFlamefiend();
        harness.passBothPriorities();

        harness.getPermanentRemovalService().removePermanentToGraveyard(gd,
                findPermanent(player1, "Kuldotha Flamefiend"));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Kuldotha Flamefiend");
        harness.assertInGraveyard(player1, "Ornithopter");
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Its controller chooses which artifact to sacrifice as the ability resolves")
    void controllerChoosesArtifact() {
        Permanent kept = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        harness.declareDivision(Map.of(player2.getId(), 4));
        castFlamefiend();
        resolveAllTriggers();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultiplePermanentsChosen(player1, List.of(sacrificed.getId()));

        assertThat(findPermanents(player1, "Ornithopter")).containsExactly(kept);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Two of its abilities on the stack keep their own divisions")
    void twoAbilitiesKeepTheirOwnDivisions() {
        Permanent firstArtifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        harness.addToBattlefield(player1, new Ornithopter());
        harness.declareDivision(Map.of(player2.getId(), 4));
        harness.enterBattlefieldAndReturn(player1, new KuldothaFlamefiend());
        harness.declareDivision(Map.of(player1.getId(), 4));
        harness.enterBattlefieldAndReturn(player1, new KuldothaFlamefiend());

        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultiplePermanentsChosen(player1, List.of(firstArtifact.getId()));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 16);
        harness.assertLife(player2, 16);
    }
}
