package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GoblinPiker;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LoxodonWarhammer;
import com.github.laxika.magicalvibes.cards.n.NarodTheBeigeFlower;
import com.github.laxika.magicalvibes.cards.r.RabidBite;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarkOfDoran.class, GrizzlyBears.class, GoblinPiker.class, HillGiant.class, LoxodonWarhammer.class,
        NarodTheBeigeFlower.class, RabidBite.class})
class BarkOfDoranTest extends BaseCardTest {

    @Test
    @DisplayName("Equip pays one mana and attaches only when it resolves")
    void equipPaysOneManaAndResolves() {
        Permanent bark = addBarkReady(player1);
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, creature.getId());

        assertThat(bark.isAttached()).isFalse();
        harness.passBothPriorities();
        assertThat(bark.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveCombatDamage(gd, creature)).isEqualTo(3);
    }

    @Test
    @DisplayName("Equip can't be activated without mana to pay for it")
    void equipRequiresMana() {
        Permanent bark = addBarkReady(player1);
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(bark.isAttached()).isFalse();
    }

    @Test
    @DisplayName("Equip can't target an opponent's creature")
    void cannotEquipOpponentsCreature() {
        Permanent bark = addBarkReady(player1);
        Permanent creature = addReadyCreature(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature you control");
        assertThat(bark.isAttached()).isFalse();
    }

    @Test
    @DisplayName("Equip can't be activated during combat")
    void cannotEquipDuringCombat() {
        Permanent bark = addBarkReady(player1);
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
        assertThat(bark.isAttached()).isFalse();
    }

    @Test
    @DisplayName("Two Barks add their toughness boosts and damage equals the final toughness once")
    void multipleEquipmentUseFinalToughnessWithoutMultiplyingDamage() {
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());
        addBarkReady(player1).setAttachedTo(creature.getId());
        addBarkReady(player1).setAttachedTo(creature.getId());
        creature.setAttacking(true);

        resolveCombat();

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Casting Bark of Doran and resolving puts it on the battlefield unattached")
    void castingAndResolvingPutsOnBattlefield() {
        harness.setHand(player1, List.of(new BarkOfDoran()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Bark of Doran")
                        && !p.isAttached());
    }

    @Test
    @DisplayName("Equipped creature gets +0/+1")
    void equippedCreatureGetsToughnessBoost() {
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());
        Permanent bark = addBarkReady(player1);
        bark.setAttachedTo(creature.getId());

        // GrizzlyBears base 2/2, with Bark becomes 2/3
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
    }

    @Test
    @DisplayName("Equipped creature loses boost when Bark of Doran is removed")
    void creatureLosesBoostWhenEquipmentRemoved() {
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());
        Permanent bark = addBarkReady(player1);
        bark.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);

        gd.playerBattlefields.get(player1.getId()).remove(bark);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Bark of Doran does not affect unequipped creatures")
    void doesNotAffectOtherCreatures() {
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());
        Permanent otherCreature = addReadyCreature(player1, new GrizzlyBears());
        Permanent bark = addBarkReady(player1);
        bark.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectivePower(gd, otherCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, otherCreature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Unblocked attacker with toughness > power deals toughness as combat damage")
    void unblockedAttackerDealsToughnessAsDamage() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        // GrizzlyBears 2/2 + Bark = 2/3, toughness > power → deals 3
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());
        Permanent bark = addBarkReady(player1);
        bark.setAttachedTo(creature.getId());
        creature.setAttacking(true);

        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17); // 20 - 3
    }

    @Test
    @DisplayName("getEffectiveCombatDamage returns toughness when toughness > power")
    void effectiveCombatDamageReturnsToughness() {
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());
        Permanent bark = addBarkReady(player1);
        bark.setAttachedTo(creature.getId());

        // GrizzlyBears 2/2 + Bark = 2/3, toughness > power
        assertThat(gqs.getEffectiveCombatDamage(gd, creature)).isEqualTo(3);
    }

    @Test
    @DisplayName("Blocked attacker with toughness > power deals toughness-based damage to blocker")
    void blockedAttackerDealsToughnessToBlocker() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        // GrizzlyBears 2/2 + Bark = 2/3 attacks, blocked by GrizzlyBears 2/2
        Permanent attacker = addReadyCreature(player1, new GrizzlyBears());
        Permanent bark = addBarkReady(player1);
        bark.setAttachedTo(attacker.getId());
        attacker.setAttacking(true);

        Permanent blocker = addReadyCreature(player2, new GrizzlyBears());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();

        // Attacker deals 3 damage (toughness) to blocker with 2 toughness → blocker dies
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        // Blocker deals 2 damage to attacker with 3 toughness → attacker survives
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Blocker with Bark of Doran deals toughness as combat damage")
    void blockerDealsToughnessAsDamage() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        // Player1 attacks with HillGiant (3/3)
        Permanent attacker = addReadyCreature(player1, new HillGiant());
        attacker.setAttacking(true);

        // Player2 blocks with GrizzlyBears 2/2 + Bark = 2/3, deals 3 toughness-based damage
        Permanent blocker = addReadyCreature(player2, new GrizzlyBears());
        Permanent bark = addBarkReady(player2);
        bark.setAttachedTo(blocker.getId());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();

        // HillGiant (3/3) takes 3 damage from blocker → dies
        harness.assertNotOnBattlefield(player1, "Hill Giant");
        harness.assertInGraveyard(player1, "Hill Giant");
    }

    @Test
    @DisplayName("When power equals toughness after boost, creature uses power for combat damage")
    void powerEqualsToughnessUsesPower() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        // GoblinPiker 2/1 + Bark = 2/2, toughness equals power → uses power (2)
        Permanent creature = addReadyCreature(player1, new GoblinPiker());
        Permanent bark = addBarkReady(player1);
        bark.setAttachedTo(creature.getId());
        creature.setAttacking(true);

        assertThat(gqs.getEffectiveCombatDamage(gd, creature)).isEqualTo(2);

        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18); // 20 - 2
    }

    @Test
    @DisplayName("When power > toughness despite boost, creature uses power for combat damage")
    void powerGreaterThanToughnessUsesPower() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        // GrizzlyBears 2/2 + Bark (+0/+1) + Warhammer (+3/+0) = 5/3, power > toughness
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());
        Permanent bark = addBarkReady(player1);
        bark.setAttachedTo(creature.getId());
        Permanent warhammer = addEquipmentReady(player1, new LoxodonWarhammer());
        warhammer.setAttachedTo(creature.getId());
        creature.setAttacking(true);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveCombatDamage(gd, creature)).isEqualTo(5);

        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15); // 20 - 5
    }

    @Test
    @DisplayName("Unequipped creature uses normal power for combat damage")
    void unequippedCreatureUsesNormalPower() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        // Bark equipped on creature1, creature2 is unequipped
        Permanent creature1 = addReadyCreature(player1, new GrizzlyBears());
        Permanent bark = addBarkReady(player1);
        bark.setAttachedTo(creature1.getId());

        Permanent creature2 = addReadyCreature(player1, new GrizzlyBears());
        creature2.setAttacking(true);
        // creature1 does NOT attack — only creature2 attacks unblocked

        resolveCombat();

        // creature2 deals normal 2 power damage
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18); // 20 - 2
        assertThat(gqs.getEffectiveCombatDamage(gd, creature2)).isEqualTo(2);
    }

    @Test
    @DisplayName("Bark of Doran can be moved to another creature")
    void canReEquipToAnotherCreature() {
        Permanent bark = addBarkReady(player1);
        Permanent creature1 = addReadyCreature(player1, new GrizzlyBears());
        Permanent creature2 = addReadyCreature(player1, new GrizzlyBears());

        bark.setAttachedTo(creature1.getId());
        assertThat(gqs.getEffectiveToughness(gd, creature1)).isEqualTo(3);
        assertThat(gqs.getEffectiveCombatDamage(gd, creature1)).isEqualTo(3);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, null, creature2.getId());
        harness.passBothPriorities();

        assertThat(bark.getAttachedTo()).isEqualTo(creature2.getId());
        // creature1 loses boost and combat damage effect
        assertThat(gqs.getEffectiveToughness(gd, creature1)).isEqualTo(2);
        assertThat(gqs.getEffectiveCombatDamage(gd, creature1)).isEqualTo(2);
        // creature2 gains boost and combat damage effect
        assertThat(gqs.getEffectiveToughness(gd, creature2)).isEqualTo(3);
        assertThat(gqs.getEffectiveCombatDamage(gd, creature2)).isEqualTo(3);
    }

    @Test
    @CardUsed({BarkOfDoran.class, GrizzlyBears.class, HillGiant.class, RabidBite.class})
    @DisplayName("Noncombat damage equal to the equipped creature's power uses its real power")
    void noncombatPowerDamageUsesPower() {
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());
        addBarkReady(player1).setAttachedTo(creature.getId());
        Permanent target = addReadyCreature(player2, new HillGiant());
        harness.setHand(player1, List.of(new RabidBite()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castSorcery(player1, 0, List.of(creature.getId(), target.getId()));
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(2);
        harness.assertOnBattlefield(player2, "Hill Giant");
    }

    @Test
    @CardUsed({BarkOfDoran.class, GrizzlyBears.class, NarodTheBeigeFlower.class})
    @DisplayName("Controller may choose toughness when a mana value assignment effect also applies")
    void controllerChoosesBetweenToughnessAndManaValue() {
        harness.setLife(player2, 20);
        // Grizzly Bears has mana value 2 and, with Bark, toughness 3
        Permanent creature = addReadyCreature(player1, new GrizzlyBears());
        addBarkReady(player1).setAttachedTo(creature.getId());
        harness.addToBattlefield(player1, new NarodTheBeigeFlower());
        creature.setAttacking(true);

        resolveCombat();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.assertLife(player2, 20);
        harness.handleListChoice(player1, ChoiceContext.CombatDamageAssignmentModeChoice.TOUGHNESS);
        harness.assertLife(player2, 17);
    }

    private Permanent addBarkReady(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new BarkOfDoran());
        perm.setSummoningSick(false);
        return perm;
    }

    private Permanent addEquipmentReady(Player player, com.github.laxika.magicalvibes.model.Card equipment) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, equipment);
        perm.setSummoningSick(false);
        return perm;
    }

    private Permanent addReadyCreature(Player player, com.github.laxika.magicalvibes.model.Card card) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, card);
        perm.setSummoningSick(false);
        return perm;
    }
}

