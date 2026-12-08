package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.FireDrake;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Inferno;
import com.github.laxika.magicalvibes.cards.p.PreyUpon;
import com.github.laxika.magicalvibes.cards.v.VampireNighthawk;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BloodOfTheMartyr.class, BrothersOfFire.class, FireDrake.class, Inferno.class, BlightMamba.class,
        GrizzlyBears.class, PreyUpon.class, VampireNighthawk.class, HillGiant.class})
class BloodOfTheMartyrTest extends BaseCardTest {

    @Test
    @DisplayName("Redirects damage to any creature to the spell's controller")
    void redirectsDamageToAnyCreature() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent target = addCreatureReady(player2, new FireDrake());
        Permanent brothers = addCreatureReady(player2, new BrothersOfFire());

        castBloodOfTheMartyr();

        activateBrothersOfFire(brothers, target.getId());
        acceptAllRedirectChoices();

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("A fighting creature's damage taken instead is still that creature's: its lifelink applies")
    void redirectedFightDamageIsDealtByTheFightingCreature() {
        harness.setLife(player1, 20);
        Permanent nighthawk = harness.addToBattlefieldAndReturn(player1, new VampireNighthawk());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castBloodOfTheMartyr();

        castPreyUpon(nighthawk, bears);
        acceptAllRedirectChoices();

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(nighthawk.getMarkedDamage()).isZero();
        assertThat(bears.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("A declined redirect leaves a fighting creature's damage its own: deathtouch and lifelink apply")
    void declinedFightDamageIsDealtByTheFightingCreature() {
        harness.setLife(player1, 20);
        Permanent nighthawk = harness.addToBattlefieldAndReturn(player1, new VampireNighthawk());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        castBloodOfTheMartyr();

        castPreyUpon(nighthawk, giant);
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, false);
        }

        harness.assertNotOnBattlefield(player2, "Hill Giant");
        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
    }

    @Test
    @DisplayName("The redirect expires at the end of the turn")
    void redirectExpiresAtEndOfTurn() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent target = addCreatureReady(player2, new FireDrake());
        Permanent brothers = addCreatureReady(player2, new BrothersOfFire());

        castBloodOfTheMartyr();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        activateBrothersOfFire(brothers, target.getId());
        acceptAllRedirectChoices();

        assertThat(target.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Redirects combat damage that would be dealt to a creature")
    void redirectsCombatDamageToController() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent blocker = addCreatureReady(player1, new FireDrake());
        Permanent attacker = addCreatureReady(player2, new BrothersOfFire());

        castBloodOfTheMartyr();

        declareAttackersAndPrepareBlockers(player2, List.of(indexOf(player2, attacker)));
        gs.declareBlockers(gd, player1,
                List.of(new BlockerAssignment(indexOf(player1, blocker), indexOf(player2, attacker))));
        resolveCombat(player2);
        acceptAllRedirectChoices();

        assertThat(blocker.getMarkedDamage()).isZero();
        assertThat(attacker.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
    }

    @Test
    void redirectsDamageToOwnCreature() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent target = addCreatureReady(player1, new FireDrake());
        Permanent brothers = addCreatureReady(player2, new BrothersOfFire());

        castBloodOfTheMartyr();

        activateBrothersOfFire(brothers, target.getId());
        acceptAllRedirectChoices();

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
    }

    @Test
    void doesNotRedirectDamageToPlayers() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent brothers = addCreatureReady(player2, new BrothersOfFire());

        castBloodOfTheMartyr();

        activateBrothersOfFire(brothers, player1.getId());

        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
    }

    @Test
    void redirectsSpellDamageToCreatures() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent target = addCreatureReady(player2, new FireDrake());

        castBloodOfTheMartyr();

        harness.setHand(player2, List.of(new Inferno()));
        harness.addMana(player2, ManaColor.RED, 7);
        harness.castAndResolveInstant(player2, 0);
        acceptAllRedirectChoices();

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(8);
        assertThat(gd.getLife(player2.getId())).isEqualTo(14);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    void canDeclineRedirectingDamage() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent target = addCreatureReady(player2, new FireDrake());
        Permanent brothers = addCreatureReady(player2, new BrothersOfFire());

        castBloodOfTheMartyr();

        activateBrothersOfFire(brothers, target.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(target.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
    }

    @Test
    void canDeclineCombatDamageRedirection() {
        harness.setLife(player1, 20);
        Permanent blocker = addCreatureReady(player1, new BrothersOfFire());
        Permanent attacker = addCreatureReady(player2, new BrothersOfFire());

        castBloodOfTheMartyr();

        declareAttackersAndPrepareBlockers(player2, List.of(indexOf(player2, attacker)));
        gs.declareBlockers(gd, player1,
                List.of(new BlockerAssignment(indexOf(player1, blocker), indexOf(player2, attacker))));
        resolveCombat(player2);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, false);
        }

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        harness.assertInGraveyard(player1, "Brothers of Fire");
        harness.assertInGraveyard(player2, "Brothers of Fire");
    }

    @Test
    void eachSpellControllerCanChooseAfterTheOtherDeclines() {
        Permanent target = addCreatureReady(player2, new FireDrake());
        Permanent brothers = addCreatureReady(player2, new BrothersOfFire());
        castBloodOfTheMartyr();
        harness.setHand(player2, List.of(new BloodOfTheMartyr()));
        harness.addMana(player2, ManaColor.WHITE, 3);
        harness.castAndResolveInstant(player2, 0);

        activateBrothersOfFire(brothers, target.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        PendingInteraction.MayAbilityChoice firstChoice =
                (PendingInteraction.MayAbilityChoice) gd.interaction.activeInteraction();
        Player firstPlayer = firstChoice.playerId().equals(player1.getId()) ? player1 : player2;
        Player otherPlayer = firstPlayer == player1 ? player2 : player1;
        harness.handleMayAbilityChosen(firstPlayer, false);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        PendingInteraction.MayAbilityChoice secondChoice =
                (PendingInteraction.MayAbilityChoice) gd.interaction.activeInteraction();
        assertThat(secondChoice.playerId()).isEqualTo(otherPlayer.getId());
        harness.handleMayAbilityChosen(otherPlayer, true);
        assertThat(target.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Redirected combat damage from several sources keeps each source's damage")
    void redirectedCombatDamageFromSeveralSourcesKeepsEachSource() {
        harness.setLife(player1, 20);
        Permanent mamba = addCreatureReady(player1, new BlightMamba());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());

        castBloodOfTheMartyr();

        declareAttackersAndPrepareBlockers(player2, List.of(indexOf(player2, attacker)));
        gs.declareBlockers(gd, player1, List.of(
                new BlockerAssignment(indexOf(player1, mamba), indexOf(player2, attacker)),
                new BlockerAssignment(indexOf(player1, bears), indexOf(player2, attacker))));
        resolveCombat(player2);
        harness.handleCombatDamageAssigned(player2, indexOf(player2, attacker), Map.of(mamba.getId(), 2));
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice choice) {
            // Take the 3 damage the blockers deal to the attacker; leave the Mamba's 2 alone.
            harness.handleMayAbilityChosen(player1, choice.description().renderPublic().contains("3"));
        }

        assertThat(attacker.getMarkedDamage()).isZero();
        // Blight Mamba's infect damage gives a poison counter; Grizzly Bears' damage costs life.
        assertThat(gd.playerPoisonCounters.getOrDefault(player1.getId(), 0)).isEqualTo(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
    }

    private void castBloodOfTheMartyr() {
        harness.setHand(player1, List.of(new BloodOfTheMartyr()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castAndResolveInstant(player1, 0);
    }

    private void activateBrothersOfFire(Permanent brothers, UUID targetId) {
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.RED, 2);
        harness.activateAbility(player2, indexOf(player2, brothers), null, targetId);
        harness.passBothPriorities();
    }

    private void castPreyUpon(Permanent yours, Permanent theirs) {
        harness.setHand(player1, List.of(new PreyUpon()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castSorcery(player1, 0, List.of(yours.getId(), theirs.getId()));
        harness.passBothPriorities();
    }

    private void acceptAllRedirectChoices() {
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }
    }

    private int indexOf(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }
}
