package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HowlingMine;
import com.github.laxika.magicalvibes.cards.i.IvoryMask;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.cards.r.RazorBoomerang;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.w.WarMammoth;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Backfire.class, GrizzlyBears.class, HowlingMine.class, IvoryMask.class,
        ProdigalSorcerer.class, RazorBoomerang.class, Unsummon.class, WarMammoth.class})
class BackfireTest extends BaseCardTest {

    @Test
    @DisplayName("Reflected damage doesn't target, so it is dealt to a controller with shroud")
    void reflectedDamageDoesNotTargetTheCreaturesController() {
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());
        harness.addToBattlefield(player2, new IvoryMask());
        harness.setHand(player1, List.of(new Backfire()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castEnchantment(player1, 0, sorcerer.getId());
        harness.passBothPriorities();

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 19);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A pending reflection still resolves after the creature and Backfire leave the battlefield")
    void pendingReflectionResolvesAfterTheCreatureAndAuraLeaveTheBattlefield() {
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());
        harness.setHand(player1, List.of(new Backfire(), new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castEnchantment(player1, 0, sorcerer.getId());
        harness.passBothPriorities();
        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        harness.castAndResolveInstant(player1, 0, sorcerer.getId());
        harness.assertInHand(player2, "Prodigal Sorcerer");
        harness.assertInGraveyard(player1, "Backfire");
        resolveAllTriggers();

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 19);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Reflects damage from your own enchanted creature to you once")
    void reflectsDamageFromYourOwnEnchantedCreatureToYouOnce() {
        Permanent sorcerer = addCreatureReady(player1, new ProdigalSorcerer());
        harness.setHand(player1, List.of(new Backfire()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castEnchantment(player1, 0, sorcerer.getId());
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Reflected damage is dealt to the player who controls the creature as the ability resolves")
    void reflectedDamageUsesTheCreaturesCurrentController() {
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());
        harness.setHand(player1, List.of(new Backfire()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castEnchantment(player1, 0, sorcerer.getId());
        harness.passBothPriorities();
        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        gd.playerBattlefields.get(player2.getId()).remove(sorcerer);
        gd.playerBattlefields.get(player1.getId()).add(sorcerer);
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
    }

    /** Enchants the opponent's creature with Backfire (controlled by player1). */
    private Permanent enchantOpponentCreature() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new Backfire()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castEnchantment(player1, 0, bears.getId());
        harness.passBothPriorities();

        return bears;
    }

    @Test
    @DisplayName("When the enchanted creature deals combat damage to you, that much is dealt to its controller")
    void reflectsCombatDamageToItsController() {
        enchantOpponentCreature();

        int creatureControllerLifeBefore = gd.playerLifeTotals.get(player2.getId());

        // player2 attacks player1 (the aura's controller) with the enchanted 2/2.
        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        // 2 combat damage dealt to player1 → Backfire deals 2 to player2 (the creature's controller).
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(creatureControllerLifeBefore - 2);
    }

    @Test
    @DisplayName("No reflection when the enchanted creature deals no damage to you")
    void noReflectionWithoutDamage() {
        enchantOpponentCreature();

        int creatureControllerLifeBefore = gd.playerLifeTotals.get(player2.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(creatureControllerLifeBefore);
    }

    @Test
    @DisplayName("Does not reflect damage dealt to a player other than Backfire's controller")
    void noReflectionWhenDamageHitsAnotherPlayer() {
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());

        harness.setHand(player1, List.of(new Backfire()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castEnchantment(player1, 0, sorcerer.getId());
        harness.passBothPriorities();

        int auraControllerLifeBefore = gd.playerLifeTotals.get(player1.getId());
        int creatureControllerLifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player2, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(auraControllerLifeBefore);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(creatureControllerLifeBefore - 1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Reflects noncombat damage and uses Backfire as the reflected damage source")
    void reflectsNoncombatDamageFromTheAura() {
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());

        harness.setHand(player1, List.of(new Backfire()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castEnchantment(player1, 0, sorcerer.getId());
        harness.passBothPriorities();

        int auraControllerLifeBefore = gd.playerLifeTotals.get(player1.getId());
        int creatureControllerLifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(auraControllerLifeBefore - 1);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(creatureControllerLifeBefore - 1);
        assertThat(gameLogContains("damage from Backfire")).isTrue();
    }

    @Test
    @DisplayName("Cannot enchant a noncreature permanent")
    void cannotEnchantNonCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears()); // a legal creature target must exist
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new HowlingMine());
        harness.setHand(player1, List.of(new Backfire()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Reflects trample damage from an enchanted attacker that dies in the same combat damage step")
    void reflectsCombatDamageFromACreatureThatDiesDealingIt() {
        Permanent blocker = addCreatureReady(player1, new GrizzlyBears());
        Permanent mammoth = addCreatureReady(player2, new WarMammoth());
        Permanent backfire = harness.addToBattlefieldAndReturn(player1, new Backfire());
        backfire.setAttachedTo(mammoth.getId());
        mammoth.setMarkedDamage(1);
        mammoth.setAttacking(true);
        mammoth.setAttackTarget(player1.getId());

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        resolveCombat(player2);
        harness.handleCombatDamageAssigned(player2, 0, Map.of(blocker.getId(), 2, player1.getId(), 1));
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "War Mammoth");
        harness.assertInGraveyard(player1, "Backfire");
        harness.assertLife(player1, 19);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Does not reflect damage an Equipment deals through the enchanted creature's ability")
    void noReflectionWhenAnEquipmentDealsTheDamage() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent boomerang = harness.addToBattlefieldAndReturn(player2, new RazorBoomerang());
        boomerang.setAttachedTo(bears.getId());
        Permanent backfire = harness.addToBattlefieldAndReturn(player1, new Backfire());
        backfire.setAttachedTo(bears.getId());

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 20);
    }
}
