package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GhituFireEater;
import com.github.laxika.magicalvibes.cards.g.GiantCockroach;
import com.github.laxika.magicalvibes.cards.p.Pariah;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TreacherousLink.class, GiantCockroach.class, GhituFireEater.class, ThranLens.class, Pariah.class})
class TreacherousLinkTest extends BaseCardTest {

    @Test
    @DisplayName("Redirects noncombat damage to the enchanted creature's controller")
    void redirectsNoncombatDamageToEnchantedCreatureController() {
        Permanent target = addCreatureReady(player2, new GiantCockroach());
        Permanent fireEater = addCreatureReady(player1, new GhituFireEater());
        castTreacherousLink(target);

        harness.activateAbility(player1, indexOf(player1, fireEater), null, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Redirects combat damage to the enchanted creature's controller")
    void redirectsCombatDamageToEnchantedCreatureController() {
        Permanent target = addCreatureReady(player2, new GiantCockroach());
        Permanent link = castTreacherousLink(target);
        Permanent attacker = addCreatureReady(player1, new GiantCockroach());

        declareAttackersAndPrepareBlockers(List.of(indexOf(player1, attacker)));
        gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(indexOf(player2, target), indexOf(player1, attacker))));
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(link);
    }

    @Test
    @DisplayName("Stops redirecting damage after the Aura becomes unattached")
    void stopsRedirectingWhenUnattached() {
        Permanent target = addCreatureReady(player2, new GiantCockroach());
        Permanent fireEater = addCreatureReady(player1, new GhituFireEater());
        Permanent link = castTreacherousLink(target);
        link.setAttachedTo(null);

        harness.activateAbility(player1, indexOf(player1, fireEater), null, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreature() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ThranLens());
        harness.setHand(player1, List.of(new TreacherousLink()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Redirects damage to your own enchanted creature to you")
    void redirectsDamageToOwnCreature() {
        Permanent target = addCreatureReady(player1, new GiantCockroach());
        Permanent fireEater = addCreatureReady(player2, new GhituFireEater());
        castTreacherousLink(target);

        harness.activateAbility(player2, indexOf(player2, fireEater), null, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Pariah redirects damage arriving at the controller through Treacherous Link")
    void redirectedDamageStillAppliesPariah() {
        Permanent target = addCreatureReady(player2, new GiantCockroach());
        Permanent recipient = addCreatureReady(player2, new GiantCockroach());
        Permanent fireEater = addCreatureReady(player1, new GhituFireEater());
        castTreacherousLink(target);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Pariah()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castEnchantment(player2, 0, recipient.getId());
        harness.passBothPriorities();

        harness.activateAbility(player1, indexOf(player1, fireEater), null, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target).doesNotContain(recipient);
    }

    private Permanent castTreacherousLink(Permanent target) {
        harness.setHand(player1, List.of(new TreacherousLink()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castEnchantment(player1, 0, target.getId());
        harness.passBothPriorities();
        return findPermanent(player1, "Treacherous Link");
    }

    private int indexOf(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }

    @Test
    @DisplayName("Treacherous Link and Pariah on the same creature each redirect the damage only once")
    void linkAndPariahOnSameCreatureEachRedirectOnce() {
        Permanent target = addCreatureReady(player2, new GiantCockroach());
        Permanent fireEater = addCreatureReady(player1, new GhituFireEater());
        castTreacherousLink(target);
        Permanent pariah = harness.addToBattlefieldAndReturn(player2, new Pariah());
        pariah.setAttachedTo(target.getId());

        harness.activateAbility(player1, indexOf(player1, fireEater), null, target.getId());
        harness.passBothPriorities();

        // Link sends the damage to the controller, then Pariah sends it back (CR 614.5).
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
    }
}
