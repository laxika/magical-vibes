package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BayFalcon;
import com.github.laxika.magicalvibes.cards.c.CharcoalDiamond;
import com.github.laxika.magicalvibes.cards.c.Confiscate;
import com.github.laxika.magicalvibes.cards.f.FeralShadow;
import com.github.laxika.magicalvibes.cards.g.GraveServitude;
import com.github.laxika.magicalvibes.cards.v.VedalkenOrrery;
import com.github.laxika.magicalvibes.cards.w.Warthog;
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

@CardUsed({ArmorOfThorns.class, BayFalcon.class, FeralShadow.class, CharcoalDiamond.class,
        VedalkenOrrery.class, Confiscate.class, GraveServitude.class, Warthog.class})
class ArmorOfThornsTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature gets +2/+2")
    void enchantedCreatureGetsBoost() {
        Permanent falcon = addCreatureReady(player1, new BayFalcon());

        Permanent aura = new Permanent(new ArmorOfThorns());
        aura.setAttachedTo(falcon.getId());
        gd.playerBattlefields.get(player1.getId()).add(aura);

        assertThat(gqs.getEffectivePower(gd, falcon)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, falcon)).isEqualTo(3);

        gd.playerBattlefields.get(player1.getId()).remove(aura);

        assertThat(gqs.getEffectivePower(gd, falcon)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, falcon)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cast at sorcery speed, it stays on the battlefield through cleanup")
    void castAtSorcerySpeedSurvivesCleanup() {
        Permanent falcon = addCreatureReady(player1, new BayFalcon());
        harness.setHand(player1, List.of(new ArmorOfThorns()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castEnchantment(player1, 0, falcon.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, falcon)).isEqualTo(3);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.withAutoStop(TurnStep.CLEANUP, () -> harness.passUntil(TurnStep.CLEANUP));

        harness.assertOnBattlefield(player1, "Armor of Thorns");
    }

    @Test
    @DisplayName("Cast during a main phase with a spell on the stack, it is sacrificed at cleanup")
    void castWithAnotherSpellOnStackIsSacrificedAtCleanup() {
        Permanent falcon = addCreatureReady(player1, new BayFalcon());
        harness.castFromHand(player1, new BayFalcon(), "{1}{U}");
        harness.setHand(player1, List.of(new ArmorOfThorns()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castEnchantment(player1, 0, falcon.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Armor of Thorns");

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.withAutoStop(TurnStep.CLEANUP, () -> harness.passUntil(TurnStep.CLEANUP));

        harness.assertOnBattlefield(player1, "Armor of Thorns");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Armor of Thorns");
        harness.assertInGraveyard(player1, "Armor of Thorns");
    }

    @Test
    @DisplayName("Cast when a sorcery couldn't be cast, its controller sacrifices it at cleanup")
    void castAtInstantSpeedIsSacrificedAtCleanup() {
        Permanent falcon = addCreatureReady(player1, new BayFalcon());
        harness.setHand(player1, List.of(new ArmorOfThorns()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();

        harness.castEnchantment(player1, 0, falcon.getId());
        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, harness::passBothPriorities);

        harness.assertOnBattlefield(player1, "Armor of Thorns");

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.withAutoStop(TurnStep.CLEANUP, () -> harness.passUntil(TurnStep.CLEANUP));

        harness.assertOnBattlefield(player1, "Armor of Thorns");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Armor of Thorns");
        harness.assertInGraveyard(player1, "Armor of Thorns");
    }

    @Test
    @CardUsed(VedalkenOrrery.class)
    @DisplayName("Cast at instant speed with another card's flash permission, it isn't sacrificed at cleanup")
    void castUsingSeparateFlashPermissionSurvivesCleanup() {
        Permanent falcon = addCreatureReady(player1, new BayFalcon());
        harness.addToBattlefield(player1, new VedalkenOrrery());
        harness.setHand(player1, List.of(new ArmorOfThorns()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();

        harness.castEnchantment(player1, 0, falcon.getId());
        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, harness::passBothPriorities);

        harness.assertOnBattlefield(player1, "Armor of Thorns");

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.withAutoStop(TurnStep.CLEANUP, () -> harness.passUntil(TurnStep.CLEANUP));

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Armor of Thorns");
        harness.assertNotInGraveyard(player1, "Armor of Thorns");
    }

    @Test
    @CardUsed(Confiscate.class)
    @DisplayName("If another player gained control of it, that player sacrifices it at cleanup")
    void newControllerSacrificesItAtCleanup() {
        Permanent falcon = addCreatureReady(player2, new BayFalcon());
        harness.setHand(player1, List.of(new ArmorOfThorns()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.ensurePriority(player1);
        harness.castEnchantment(player1, 0, falcon.getId());
        harness.passBothPriorities();
        Permanent armor = findPermanent(player1, "Armor of Thorns");

        harness.setHand(player2, List.of(new Confiscate()));
        harness.addMana(player2, ManaColor.BLUE, 6);
        harness.ensurePriority(player2);
        harness.castEnchantment(player2, 0, armor.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Armor of Thorns");

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.withAutoStop(TurnStep.CLEANUP, () -> harness.passUntil(TurnStep.CLEANUP));
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Armor of Thorns");
        harness.assertNotOnBattlefield(player1, "Armor of Thorns");
        harness.assertInGraveyard(player1, "Armor of Thorns");
        harness.assertInGraveyard(player2, "Confiscate");
    }

    @Test
    @CardUsed({GraveServitude.class, Warthog.class})
    @DisplayName("It is put into the graveyard when the enchanted creature becomes black")
    void fallsOffWhenEnchantedCreatureBecomesBlack() {
        Permanent warthog = addCreatureReady(player1, new Warthog());
        harness.setHand(player1, List.of(new ArmorOfThorns()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castEnchantment(player1, 0, warthog.getId());
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, warthog)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, warthog)).isEqualTo(4);

        harness.setHand(player1, List.of(new GraveServitude()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castEnchantment(player1, 0, warthog.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Armor of Thorns");
        harness.assertNotOnBattlefield(player1, "Armor of Thorns");
        harness.assertOnBattlefield(player1, "Grave Servitude");
        assertThat(gqs.getEffectivePower(gd, warthog)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, warthog)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot enchant a black creature")
    void cannotEnchantBlackCreature() {
        Permanent shadow = addCreatureReady(player2, new FeralShadow());
        harness.setHand(player1, List.of(new ArmorOfThorns()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, shadow.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a nonblack creature");
    }

    @Test
    @DisplayName("Cannot enchant a noncreature permanent")
    void cannotEnchantNonCreaturePermanent() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new CharcoalDiamond());
        harness.setHand(player1, List.of(new ArmorOfThorns()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a nonblack creature");
    }

    @Test
    @DisplayName("Can enchant an opponent's nonblack creature during their main phase")
    void castDuringOpponentsMainPhaseUsesCleanupTrigger() {
        Permanent falcon = addCreatureReady(player2, new BayFalcon());
        harness.setHand(player1, List.of(new ArmorOfThorns()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.ensurePriority(player1);

        harness.castEnchantment(player1, 0, falcon.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, falcon)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, falcon)).isEqualTo(3);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.withAutoStop(TurnStep.CLEANUP, () -> harness.passUntil(TurnStep.CLEANUP));

        harness.assertOnBattlefield(player1, "Armor of Thorns");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Armor of Thorns");
        harness.assertNotOnBattlefield(player1, "Armor of Thorns");
        harness.assertOnBattlefield(player2, "Bay Falcon");
        assertThat(gqs.getEffectivePower(gd, falcon)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, falcon)).isEqualTo(1);
    }
}
