package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.l.LocthwainScorn;
import com.github.laxika.magicalvibes.cards.v.VirtueOfPersistence;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Akoum.class, GrizzlyBears.class, GroundSeal.class, HolyStrength.class, LeoninScimitar.class,
        LocthwainScorn.class, VirtueOfPersistence.class})
class AkoumTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void setupPlanarState() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new Akoum(), gd.nextTimestamp()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("A player who isn't the planar controller can cast an enchantment spell during combat")
    void anyPlayerCanCastEnchantmentAtInstantSpeed() {
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player2, List.of(new GroundSeal()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castEnchantment(player2, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The chaos ability can't target an enchanted creature and destroys the unenchanted one chosen")
    void chaosDestroysOnlyAnUnenchantedCreature() {
        Permanent enchantedCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new HolyStrength());
        aura.setAttachedTo(enchantedCreature.getId());
        Permanent unenchantedCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        chooseChaosTarget(unenchantedCreature, enchantedCreature);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(enchantedCreature);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(unenchantedCreature);
    }

    @Test
    @DisplayName("Enchanting the target in response makes it illegal, so the chaos ability doesn't destroy it")
    void auraCanSaveChaosTargetByEnchantingItBeforeResolution() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent noncreature = harness.addToBattlefieldAndReturn(player1, new GroundSeal());
        chooseChaosTarget(creature, noncreature);
        harness.setHand(player2, List.of(new HolyStrength()));
        harness.addMana(player2, ManaColor.WHITE, 1);

        harness.castEnchantment(player2, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> creature.getId().equals(permanent.getAttachedTo()));

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
    }

    @Test
    @DisplayName("Enchantment spells lose flash timing once Akoum is no longer face up")
    void flashPermissionEndsWhenAkoumLeaves() {
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        gd.planechase.faceUp.clear();
        harness.setHand(player2, List.of(new GroundSeal()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player2, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A creature spell that isn't an enchantment doesn't get flash timing")
    void flashPermissionDoesNotApplyToNonEnchantmentCreatures() {
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The planar controller can also cast an enchantment spell outside a main phase")
    void planarControllerCanCastEnchantmentAtInstantSpeed() {
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player1, List.of(new GroundSeal()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castEnchantment(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An enchantment card's sorcery Adventure doesn't get flash timing, but its enchantment face does")
    void flashPermissionDoesNotApplyToSorceryAdventureOfAnEnchantment() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player2, List.of(new VirtueOfPersistence()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.castAdventure(player2, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();

        harness.castEnchantment(player2, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A creature with only an Equipment attached isn't enchanted and can be destroyed by the chaos ability")
    void chaosCanDestroyAnEquippedCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());
        equipment.setAttachedTo(creature.getId());

        chooseChaosTarget(creature, equipment);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature).contains(equipment);
    }

    @Test
    @DisplayName("The planar controller must target their own creature when it is the only one that isn't enchanted")
    void chaosCanDestroyThePlanarControllersOwnCreature() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent enchantedCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new HolyStrength());
        aura.setAttachedTo(enchantedCreature.getId());

        chooseChaosTarget(ownCreature, enchantedCreature);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ownCreature);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(enchantedCreature);
    }

    @Test
    @DisplayName("The chaos ability is removed from the stack when every creature is enchanted")
    void chaosDoesNothingWithoutALegalTarget() {
        Permanent enchantedCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new HolyStrength());
        aura.setAttachedTo(enchantedCreature.getId());

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(enchantedCreature);
    }

    private void chooseChaosTarget(Permanent target, Permanent illegalTarget) {
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, illegalTarget.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, target.getId());
    }
}
