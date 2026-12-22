package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArlinnsWolf.class, GrizzlyBears.class, HillGiant.class})
class ArlinnsWolfTest extends BaseCardTest {

    @Test
    @DisplayName("Can't be blocked by a creature with power 2 or less")
    void cannotBeBlockedByPowerTwoOrLess() {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent wolf = addCreatureReady(player1, new ArlinnsWolf());
        wolf.setAttacking(true);

        prepareDeclareBlockers();
        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(wolf);

        assertThatThrownBy(() -> gs.declareBlockers(
                gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can be blocked by a creature with power 3 or greater")
    void canBeBlockedByPowerThreeOrGreater() {
        Permanent blocker = addCreatureReady(player2, new HillGiant());
        Permanent wolf = addCreatureReady(player1, new ArlinnsWolf());
        wolf.setAttacking(true);

        prepareDeclareBlockers();
        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(wolf);

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -3, -4})
    @DisplayName("Blocking restriction uses reduced current power, including zero and negative power")
    void cannotBeBlockedAfterPowerIsReduced(int powerModifier) {
        Permanent blocker = addCreatureReady(player2, new ArlinnsWolf());
        PermanentGrants.setPowerBoost(gd, blocker, powerModifier);
        Permanent wolf = addCreatureReady(player1, new ArlinnsWolf());
        wolf.setAttacking(true);
        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(
                gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(blocker.isBlocking()).isFalse();
    }

    @Test
    @DisplayName("A creature with printed power 2 can block after its power increases to 3")
    void canBeBlockedAfterPowerIsIncreased() {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        PermanentGrants.setPowerBoost(gd, blocker, 1);
        Permanent wolf = addCreatureReady(player1, new ArlinnsWolf());
        wolf.setAttacking(true);
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Reducing a blocker's power to 2 after it has blocked doesn't make the Wolf unblocked")
    void staysBlockedWhenBlockerPowerIsReducedAfterBlocking() {
        Permanent blocker = addCreatureReady(player2, new HillGiant());
        Permanent wolf = addCreatureReady(player1, new ArlinnsWolf());
        harness.setLife(player2, 20);
        wolf.setAttacking(true);
        prepareDeclareBlockers();
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))));

        PermanentGrants.setPowerBoost(gd, blocker, -1);

        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(2);
        assertThat(blocker.isBlocking()).isTrue();

        resolveCombat();

        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player2, "Hill Giant");
        harness.assertInGraveyard(player1, "Arlinn's Wolf");
    }

    @Test
    @DisplayName("The Wolf's evasion does not restrict what it can block")
    void canBlockAnAttackingCreatureWithPowerTwo() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent wolf = addCreatureReady(player2, new ArlinnsWolf());
        attacker.setAttacking(true);
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(wolf.isBlocking()).isTrue();
    }
}
