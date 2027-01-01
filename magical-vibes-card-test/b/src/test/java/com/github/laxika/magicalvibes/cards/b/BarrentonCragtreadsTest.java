package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.CeruleanWisps;
import com.github.laxika.magicalvibes.cards.c.CrimsonWisps;
import com.github.laxika.magicalvibes.cards.m.MudbrawlerCohort;
import com.github.laxika.magicalvibes.cards.s.SafeholdElite;
import com.github.laxika.magicalvibes.cards.t.TattermungeManiac;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarrentonCragtreads.class, CeruleanWisps.class, CrimsonWisps.class, MudbrawlerCohort.class,
        SafeholdElite.class, TattermungeManiac.class})
class BarrentonCragtreadsTest extends BaseCardTest {

    @Test
    @DisplayName("Barrenton Cragtreads can't be blocked by a red creature")
    void cannotBeBlockedByRedCreature() {
        Permanent blocker = addCreatureReady(player2, new MudbrawlerCohort());
        Permanent attacker = addCreatureReady(player1, new BarrentonCragtreads());

        assertBlockIsIllegal(blocker, attacker);
    }

    @Test
    @DisplayName("Barrenton Cragtreads can be blocked by a non-red creature")
    void canBeBlockedByNonRedCreature() {
        Permanent blocker = addCreatureReady(player2, new SafeholdElite());
        Permanent attacker = addCreatureReady(player1, new BarrentonCragtreads());

        attackAndBlock(blocker, attacker);

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Barrenton Cragtreads can't be blocked by a red and green creature")
    void cannotBeBlockedByMulticoloredRedCreature() {
        Permanent blocker = addCreatureReady(player2, new TattermungeManiac());
        Permanent attacker = addCreatureReady(player1, new BarrentonCragtreads());

        assertBlockIsIllegal(blocker, attacker);
    }

    @Test
    @DisplayName("Barrenton Cragtreads can't be blocked by a creature that became red this turn")
    void cannotBeBlockedByCreatureThatBecameRed() {
        Permanent blocker = addCreatureReady(player2, new SafeholdElite());
        Permanent attacker = addCreatureReady(player1, new BarrentonCragtreads());
        harness.setHand(player1, List.of(new CrimsonWisps()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, blocker.getId());

        assertBlockIsIllegal(blocker, attacker);
    }

    @Test
    @DisplayName("Barrenton Cragtreads can be blocked by a red creature that became blue this turn")
    void canBeBlockedByRedCreatureThatBecameBlue() {
        Permanent blocker = addCreatureReady(player2, new MudbrawlerCohort());
        Permanent attacker = addCreatureReady(player1, new BarrentonCragtreads());
        harness.setHand(player1, List.of(new CeruleanWisps()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, blocker.getId());

        attackAndBlock(blocker, attacker);

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Barrenton Cragtreads can block a red creature")
    void canBlockRedCreature() {
        Permanent blocker = addCreatureReady(player2, new BarrentonCragtreads());
        Permanent attacker = addCreatureReady(player1, new MudbrawlerCohort());

        attackAndBlock(blocker, attacker);

        assertThat(blocker.isBlocking()).isTrue();
    }

    private void assertBlockIsIllegal(Permanent blocker, Permanent attacker) {
        assertThatThrownBy(() -> attackAndBlock(blocker, attacker))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot block");
        assertThat(blocker.isBlocking()).isFalse();
    }

    private void attackAndBlock(Permanent blocker, Permanent attacker) {
        attacker.setAttacking(true);
        prepareDeclareBlockers();
        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));
    }
}
