package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Demonfire;
import com.github.laxika.magicalvibes.cards.i.IndrikStomphowler;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.cards.s.SealOfDoom;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnthemOfRakdos.class, AssaultZeppelid.class, Demonfire.class, IndrikStomphowler.class, Naturalize.class,
        SealOfDoom.class})
class AnthemOfRakdosTest extends BaseCardTest {

    @Test
    @DisplayName("An attacking creature gets +2/+0 and Anthem of Rakdos deals 1 damage to its controller")
    void boostsAttackingCreatureAndDamagesController() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        Permanent creature = addCreatureReady(player1, new AssaultZeppelid());
        harness.setHand(player1, List.of(new Demonfire()));
        harness.setLife(player1, 20);

        declareAttackers(List.of(1));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("With no cards in hand, combat damage and Anthem of Rakdos's own damage are doubled")
    void hellbentDoublesCombatDamageAndAnthemDamage() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        addCreatureReady(player1, new AssaultZeppelid());
        harness.setHand(player1, List.of());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        declareAttackers(List.of(1));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("Casting the last card in hand doubles the damage that spell deals to a player")
    void hellbentDoublesDamageFromControllerSpell() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        harness.setHand(player1, List.of(new Demonfire()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.setLife(player2, 20);

        harness.castAndResolveSorcery(player1, 0, 2, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("With no cards in hand, damage a spell deals to a creature is doubled")
    void hellbentDoublesDamageToPermanent() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        Permanent target = addCreatureReady(player2, new AssaultZeppelid());
        harness.setHand(player1, List.of(new Demonfire()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveSorcery(player1, 0, 2, target.getId());

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(target.getId()));
    }

    @Test
    @DisplayName("The attack ability triggers once for each attacking creature and only boosts attackers")
    void eachAttackerGetsItsOwnBoostAndDamageTrigger() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        Permanent first = addCreatureReady(player1, new AssaultZeppelid());
        Permanent second = addCreatureReady(player1, new AssaultZeppelid());
        Permanent nonattacker = addCreatureReady(player1, new AssaultZeppelid());
        harness.setHand(player1, List.of(new Demonfire()));
        harness.setLife(player1, 20);

        declareAttackers(List.of(1, 2));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, nonattacker)).isEqualTo(3);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Spell damage isn't doubled while a card remains in its controller's hand")
    void controllerSpellDamageIsNotDoubledWithACardRemainingInHand() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        harness.setHand(player1, List.of(new Demonfire(), new AssaultZeppelid()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.setLife(player2, 20);

        harness.castAndResolveSorcery(player1, 0, 2, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Damage from an opponent's spell isn't doubled")
    void hellbentDoesNotDoubleOpponentsSpellDamage() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Demonfire()));
        harness.addMana(player2, ManaColor.RED, 3);
        harness.setLife(player1, 20);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveSorcery(player2, 0, 2, player1.getId());

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Emptying the hand after the attack trigger is put on the stack doubles its damage")
    void hellbentChecksHandWhenAttackTriggerDealsDamage() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        Permanent creature = addCreatureReady(player1, new AssaultZeppelid());
        harness.setHand(player1, List.of(new Demonfire()));
        harness.setLife(player1, 20);

        declareAttackers(List.of(1));
        harness.setHand(player1, List.of());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Gaining a card in hand before the attack trigger resolves stops its damage being doubled")
    void gainingACardBeforeAttackTriggerResolvesDisablesHellbent() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        Permanent creature = addCreatureReady(player1, new AssaultZeppelid());
        harness.setHand(player1, List.of());
        harness.setLife(player1, 20);

        declareAttackers(List.of(1));
        harness.setHand(player1, List.of(new Demonfire()));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("The attack boost wears off at end of turn")
    void attackBoostWearsOffAtEndOfTurn() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        Permanent creature = addCreatureReady(player1, new AssaultZeppelid());

        declareAttackers(List.of(1));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
    }

    @Test
    @DisplayName("The attack trigger still deals damage to its controller after the attacking creature is destroyed")
    void damagesControllerWhenAttackerLeavesBeforeTriggerResolves() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        Permanent creature = addCreatureReady(player1, new AssaultZeppelid());
        harness.addToBattlefield(player1, new SealOfDoom());
        harness.setHand(player1, List.of(new Demonfire()));
        harness.setLife(player1, 20);

        declareAttackers(List.of(1));
        harness.activateAbility(player1, 2, null, creature.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Assault Zeppelid");
        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("The attack trigger resolves without doubling after Anthem of Rakdos leaves the battlefield")
    void triggerResolvesUndoubledAfterAnthemLeaves() {
        Permanent anthem = harness.addToBattlefieldAndReturn(player1, new AnthemOfRakdos());
        Permanent creature = addCreatureReady(player1, new AssaultZeppelid());
        harness.setHand(player1, List.of(new Naturalize()));
        harness.setLife(player1, 20);

        declareAttackers(List.of(1));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveInstant(player1, 0, anthem.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Anthem of Rakdos");
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("An opponent's attack doesn't trigger it, but the damage your blocker deals is doubled")
    void hellbentDoublesBlockerDamageWithoutTriggeringForOpponentsAttack() {
        Permanent attacker = addCreatureReady(player2, new IndrikStomphowler());
        addCreatureReady(player1, new AssaultZeppelid());
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        harness.setHand(player1, List.of());
        harness.setLife(player1, 20);

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(4);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        resolveCombat(player2);

        harness.assertInGraveyard(player2, "Indrik Stomphowler");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Two Anthems of Rakdos each double the damage, for four times as much")
    void twoAnthemsQuadrupleDamage() {
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        harness.addToBattlefield(player1, new AnthemOfRakdos());
        harness.setHand(player1, List.of(new Demonfire()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.setLife(player2, 20);

        harness.castAndResolveSorcery(player1, 0, 2, player2.getId());

        harness.assertLife(player2, 12);
    }
}
