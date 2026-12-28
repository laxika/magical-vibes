package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.cards.c.Cloudshift;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceArchitectOfThought;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvengingArrow.class, GrizzlyBears.class, ProdigalSorcerer.class, JaceArchitectOfThought.class,
        Cloudshift.class})
class AvengingArrowTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys a creature that dealt combat damage to a player this turn")
    void destroysCreatureThatDealtCombatDamage() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        dealCombatDamage(player2, bears);
        harness.assertLife(player1, 18);

        castArrow(bears);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Destroys an attacker that dealt combat damage only to its blocker")
    void destroysCreatureThatDealtCombatDamageToBlocker() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player1, new ProdigalSorcerer());
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);
        dealCombatDamage(player2, bears);
        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player1, "Prodigal Sorcerer");
        harness.assertOnBattlefield(player2, "Grizzly Bears");

        castArrow(bears);

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cannot target a creature whose combat damage was all prevented")
    void cannotTargetCreatureWhoseDamageWasPrevented() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Prevention.add(gd, PreventDamageEffect.allCombat());
        dealCombatDamage(player2, bears);
        harness.assertLife(player1, 20);

        assertCannotTarget(bears);
    }

    @Test
    @DisplayName("Damage dealt on a previous turn does not qualify, but new damage this turn does")
    void damageFromPreviousTurnDoesNotQualify() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        DamageHistoryFixtures.damageBySource(gd, bears.getId(), 2);
        harness.beginTurnOf(player2);

        assertCannotTarget(bears);

        DamageHistoryFixtures.damageBySource(gd, bears.getId(), 2);
        castArrow(bears);
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed({AvengingArrow.class, ProdigalSorcerer.class, Cloudshift.class})
    @DisplayName("Cannot target a creature that left and returned after dealing damage, because it is a new object")
    void cannotTargetCreatureThatReturnedAsNewObject() {
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());
        harness.activateAbility(player2, indexOf(player2, sorcerer), null, player1.getId());
        harness.passBothPriorities();
        harness.assertLife(player1, 19);
        harness.setHand(player2, List.of(new Cloudshift()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player2, 0, sorcerer.getId());

        Permanent returned = findPermanent(player2, "Prodigal Sorcerer");
        assertThat(returned.getId()).isNotEqualTo(sorcerer.getId());
        assertCannotTarget(returned);
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent that dealt damage this turn")
    void cannotTargetNoncreatureThatDealtDamage() {
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceArchitectOfThought());
        jace.setCounterCount(CounterType.LOYALTY, 4);
        DamageHistoryFixtures.damageBySource(gd, jace.getId(), 2);

        assertCannotTarget(jace);
    }

    @Test
    @DisplayName("Destroys a creature that dealt noncombat damage to a creature this turn")
    void destroysCreatureThatDealtNoncombatDamageToACreature() {
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbility(player2, indexOf(player2, sorcerer), null, bears.getId());
        harness.passBothPriorities();

        castArrow(sorcerer);

        harness.assertNotOnBattlefield(player2, "Prodigal Sorcerer");
        harness.assertInGraveyard(player2, "Prodigal Sorcerer");
    }

    @Test
    @DisplayName("Cannot target a creature that dealt no damage this turn")
    void cannotTargetCreatureThatDealtNoDamage() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new AvengingArrow()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a creature that was only dealt damage itself")
    void cannotTargetCreatureThatOnlyTookDamage() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        DamageHistoryFixtures.damageToPermanent(gd, bears.getId());

        harness.setHand(player1, List.of(new AvengingArrow()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A regeneration shield saves the creature — destruction is not regeneration-proof")
    void regenerationShieldSavesTheCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        WaitingEffects.addRegenerationShields(gd, bears.getId(), 1);
        DamageHistoryFixtures.damageBySource(gd, bears.getId(), 2);

        castArrow(bears);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }


    @Test
    @DisplayName("Destroys a creature that dealt noncombat damage to a player")
    void destroysCreatureThatDealtNoncombatDamageToPlayer() {
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());
        harness.activateAbility(player2, indexOf(player2, sorcerer), null, player1.getId());
        harness.passBothPriorities();
        harness.assertLife(player1, 19);
        castArrow(sorcerer);
        harness.assertInGraveyard(player2, "Prodigal Sorcerer");
        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("Destroys a creature that dealt damage only to a planeswalker")
    void destroysCreatureThatDamagedPlaneswalker() {
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceArchitectOfThought());
        jace.setCounterCount(CounterType.LOYALTY, 4);
        harness.activateAbility(player2, indexOf(player2, sorcerer), null, jace.getId());
        harness.passBothPriorities();
        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        castArrow(sorcerer);
        harness.assertInGraveyard(player2, "Prodigal Sorcerer");
        harness.assertOnBattlefield(player1, "Jace, Architect of Thought");
        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("Damage still qualifies after the damaged creature dies")
    void destroysCreatureAfterItsDamageVictimDies() {
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());
        Permanent victim = addCreatureReady(player1, new ProdigalSorcerer());
        harness.activateAbility(player2, indexOf(player2, sorcerer), null, victim.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Prodigal Sorcerer");
        castArrow(sorcerer);
        harness.assertInGraveyard(player2, "Prodigal Sorcerer");
    }

    @Test
    @DisplayName("Can destroy your own creature after it dealt damage")
    void destroysOwnCreatureThatDealtDamage() {
        Permanent sorcerer = addCreatureReady(player1, new ProdigalSorcerer());
        harness.activateAbility(player1, indexOf(player1, sorcerer), null, player2.getId());
        harness.passBothPriorities();
        castArrow(sorcerer);
        harness.assertInGraveyard(player1, "Prodigal Sorcerer");
        harness.assertLife(player2, 19);
    }

    private void dealCombatDamage(Player attackingPlayer, Permanent attacker) {
        attacker.setAttacking(true);
        harness.forceActivePlayer(attackingPlayer);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.resolveCombatDamage();
    }

    private void assertCannotTarget(Permanent target) {
        harness.setHand(player1, List.of(new AvengingArrow()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castArrow(Permanent target) {
        harness.setHand(player1, List.of(new AvengingArrow()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private int indexOf(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }

    @Test
    @DisplayName("A player with a stop on the combat damage step can cast it on a creature that just dealt damage (CR 510.3)")
    void castInTheCombatDamageStepWhenTheDamageTriggeredNothing() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> {
            bears.setAttacking(true);
            resolveCombat(player2);
            harness.assertLife(player1, 18);
            assertThat(gd.currentStep).isEqualTo(TurnStep.COMBAT_DAMAGE);
            assertThat(bears.isAttacking()).isTrue();

            harness.passPriority(player2);
            castArrow(bears);
            harness.assertInGraveyard(player2, "Grizzly Bears");
        });
    }

    @Test
    @DisplayName("Without a stop, players with nothing to do pass through the combat damage step on their own")
    void playersWithoutAStopPassThroughTheCombatDamageStep() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        bears.setAttacking(true);
        resolveCombat(player2);

        harness.assertLife(player1, 18);
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
    }
}
