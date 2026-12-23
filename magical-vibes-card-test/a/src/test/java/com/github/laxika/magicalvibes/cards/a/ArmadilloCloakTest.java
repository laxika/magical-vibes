package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.r.RazorBoomerang;
import com.github.laxika.magicalvibes.cards.f.FlaringPain;
import com.github.laxika.magicalvibes.cards.g.GideonBlackblade;
import com.github.laxika.magicalvibes.cards.n.NomadicElf;
import com.github.laxika.magicalvibes.cards.p.PhyrexianAltar;
import com.github.laxika.magicalvibes.cards.s.SamiteArcher;
import com.github.laxika.magicalvibes.cards.t.ThrashingWumpus;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArmadilloCloak.class, FlaringPain.class, GideonBlackblade.class, NomadicElf.class,
        PhyrexianAltar.class, RazorBoomerang.class, SamiteArcher.class, ThrashingWumpus.class})
class ArmadilloCloakTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature gets +2/+2 and trample")
    void enchantedCreatureGetsBoostAndTrample() {
        Permanent creature = addCreatureReady(player1, new NomadicElf());
        attachCloak(player1, creature);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Aura controller gains life from combat damage, including when the creature dies")
    void auraControllerGainsLifeFromCombatDamageWhenCreatureDies() {
        NomadicElf card = new NomadicElf();
        card.setPower(1);
        Permanent creature = addCreatureReady(player1, card);
        creature.setAttacking(true);
        attachCloak(player1, creature);

        NomadicElf blockerCard = new NomadicElf();
        blockerCard.setPower(8);
        blockerCard.setToughness(8);
        Permanent blocker = addCreatureReady(player2, blockerCard);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);
        harness.setLife(player1, 10);

        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0, Map.of(blocker.getId(), 3));
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(13);
        harness.assertInGraveyard(player1, "Armadillo Cloak");
    }

    @Test
    @DisplayName("Aura controller gains life from noncombat damage to a player")
    void auraControllerGainsLifeFromNoncombatDamage() {
        Permanent creature = addCreatureReady(player1, new SamiteArcher());
        attachCloak(player2, creature);
        harness.setLife(player1, 10);
        harness.setLife(player2, 10);

        harness.activateAbility(player1, 0, 1, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(9);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(10);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("Noncombat damage to a creature also triggers life gain")
    void noncombatDamageToCreatureGainsLife() {
        Permanent archer = addCreatureReady(player1, new SamiteArcher());
        Permanent target = addCreatureReady(player2, new NomadicElf());
        attachCloak(player2, archer);
        harness.setLife(player1, 10);
        harness.setLife(player2, 10);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(target.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(11);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("Each Cloak triggers independently for the same damage")
    void multipleCloaksEachGainLife() {
        Permanent archer = addCreatureReady(player1, new SamiteArcher());
        attachCloak(player1, archer);
        attachCloak(player1, archer);
        harness.setLife(player1, 10);
        harness.setLife(player2, 10);

        harness.activateAbility(player1, 0, 1, null, player2.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(12);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(9);
    }

    @Test
    @DisplayName("Fully prevented damage does not trigger life gain")
    void preventedDamageDoesNotGainLife() {
        Permanent archer = addCreatureReady(player1, new SamiteArcher());
        addCreatureReady(player2, new SamiteArcher());
        attachCloak(player1, archer);
        harness.setLife(player1, 10);
        harness.setLife(player2, 10);

        harness.activateAbility(player2, 0, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 1, null, player2.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(10);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("Life gain trigger still resolves after its Aura leaves the battlefield")
    void lifeGainResolvesAfterAuraLeavesBattlefield() {
        Permanent archer = addCreatureReady(player1, new SamiteArcher());
        attachCloak(player2, archer);
        Permanent aura = findPermanent(player2, "Armadillo Cloak");
        harness.setLife(player2, 10);

        harness.activateAbility(player1, 0, 1, null, player2.getId());
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(9);
        gd.playerBattlefields.get(player2.getId()).remove(aura);
        gd.playerGraveyards.get(player2.getId()).add(aura.getCard());
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("Trample damage to a blocker and player both count toward life gain")
    void trampleDamageGainsLifeForAllDamageDealt() {
        Permanent attacker = addCreatureReady(player1, new NomadicElf());
        attacker.setAttacking(true);
        attachCloak(player1, attacker);
        Permanent blocker = addCreatureReady(player2, new NomadicElf());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);
        harness.setLife(player1, 10);
        harness.setLife(player2, 10);

        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0,
                Map.of(blocker.getId(), 2, player2.getId(), 2));
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(14);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(8);
        harness.assertInGraveyard(player2, "Nomadic Elf");
        harness.assertOnBattlefield(player1, "Armadillo Cloak");
    }

    @Test
    @DisplayName("Resolves attached to a creature an opponent controls")
    void resolvesAttachedToOpponentsCreature() {
        Permanent creature = addCreatureReady(player2, new NomadicElf());
        giveCloakWithMana();

        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Armadillo Cloak").getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
    }

    @Test
    @DisplayName("Can't target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        addCreatureReady(player2, new NomadicElf());
        Permanent altar = harness.addToBattlefieldAndReturn(player1, new PhyrexianAltar());
        giveCloakWithMana();

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, altar.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Life gain can't save the Aura's controller from lethal damage by the enchanted creature")
    void lethalDamageEndsGameBeforeLifeGain() {
        Permanent archer = addCreatureReady(player1, new SamiteArcher());
        attachCloak(player2, archer);
        harness.setLife(player2, 1);

        harness.activateAbility(player1, 0, 1, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Noncombat damage dealt to several creatures and players at once triggers once for the total")
    void simultaneousNoncombatDamageTriggersOnce() {
        Permanent wumpus = addCreatureReady(player1, new ThrashingWumpus());
        attachCloak(player1, wumpus);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 19);
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        // 1 damage each to the Wumpus and both players.
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Noncombat damage to a planeswalker that is also a creature is counted only once")
    void damageToPlaneswalkerCreatureIsCountedOnce() {
        Permanent wumpus = addCreatureReady(player1, new ThrashingWumpus());
        attachCloak(player1, wumpus);
        Permanent gideon = harness.addToBattlefieldAndReturn(player1, new GideonBlackblade());
        gideon.setCounterCount(CounterType.LOYALTY, 4);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new FlaringPain(), "{1}{R}");
        harness.passBothPriorities();
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gideon.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        assertThat(gideon.getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player1, 19);

        resolveAllTriggers();

        // 1 damage each to the Wumpus, Gideon and both players.
        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("Damage an Equipment deals through the enchanted creature's ability gains no life")
    void damageDealtByAnEquipmentGainsNoLife() {
        Permanent creature = addCreatureReady(player1, new NomadicElf());
        attachCloak(player1, creature);
        Permanent boomerang = harness.addToBattlefieldAndReturn(player1, new RazorBoomerang());
        boomerang.setAttachedTo(creature.getId());
        Permanent target = addCreatureReady(player2, new NomadicElf());
        harness.setLife(player1, 10);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(target.getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player1, 10);
    }

    private void giveCloakWithMana() {
        harness.setHand(player1, List.of(new ArmadilloCloak()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
    }

    private void attachCloak(Player controller, Permanent creature) {
        Permanent aura = harness.addToBattlefieldAndReturn(controller, new ArmadilloCloak());
        aura.setAttachedTo(creature.getId());
    }
}
